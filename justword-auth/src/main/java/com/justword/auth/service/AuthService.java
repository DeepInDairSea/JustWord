package com.justword.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.justword.auth.entity.User;
import com.justword.auth.entity.AdminUser;
import com.justword.auth.enums.LoginType;
import com.justword.auth.mapper.AdminUserMapper;
import com.justword.auth.mapper.UserMapper;
import com.justword.common.dto.UserDTO;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.common.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final UserMapper userMapper;
    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;
    private final StringRedisTemplate redisTemplate;
    private final UserEventPublisher userEventPublisher;
    
    private static final String REFRESH_TOKEN_PREFIX = "refresh_token:";
    private static final long REFRESH_TOKEN_EXPIRE_DAYS = 7;
    
    /**
     * 用户注册
     */
    @Transactional(rollbackFor = Exception.class)
    public UserDTO register(String username, String password, String nickname) {
        // 检查用户名是否已存在
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        if (userMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException(ResultCode.USER_ALREADY_EXISTS);
        }
        
        // 创建用户
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname : username);
//        user.setAvatar("https://via.placeholder.com/100");
        //使用默认头像
        user.setAvatar("https://img2.baidu.com/it/u=1678437142,1513009508&fm=253&fmt=auto&app=138&f=JPEG?w=800&h=800");

        user.setCreateTime(java.time.LocalDateTime.now());
        user.setUpdateTime(java.time.LocalDateTime.now());
        
        userMapper.insert(user);
        
        // 发送用户创建事件到 MQ，异步同步到 Redis 缓存
        userEventPublisher.publishUserCreated(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatar(),
                user.getEmail(),
                user.getBio()
        );
        
        // 转换为 DTO
        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return userDTO;
    }
    
    /**
     * 用户登录
     */
    public Map<String, Object> login(String username, String password, String loginType) {
        LoginType type = LoginType.from(loginType);
        return switch (type) {
            case ADMIN -> loginAdmin(username, password);
            case USER -> loginUser(username, password);
        };
    }

    private Map<String, Object> loginUser(String username, String password) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(queryWrapper);

        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(ResultCode.USERNAME_OR_PASSWORD_ERROR);
        }

        String accessToken = JwtUtil.generateAccessToken(user.getId(), user.getUsername(), LoginType.USER.name());
        String refreshToken = JwtUtil.generateRefreshToken(user.getId(), user.getUsername(), LoginType.USER.name());
        Objects.requireNonNull(refreshToken, "refreshToken must not be null");

        String refreshTokenKey = REFRESH_TOKEN_PREFIX + LoginType.USER.name().toLowerCase(Locale.ROOT) + ":" + user.getId();
        redisTemplate.opsForValue().set(refreshTokenKey, refreshToken,
                REFRESH_TOKEN_EXPIRE_DAYS, TimeUnit.DAYS);

        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        result.put("refreshToken", refreshToken);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", 7200);

        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        userDTO.setPassword(null);
        result.put("user", userDTO);

        userEventPublisher.publishUserUpdated(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getAvatar(),
                user.getEmail(),
                user.getBio()
        );

        return result;
    }

    private Map<String, Object> loginAdmin(String username, String password) {
        LambdaQueryWrapper<AdminUser> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(AdminUser::getUsername, username);
        AdminUser admin = adminUserMapper.selectOne(queryWrapper);

        if (admin == null || admin.getStatus() != null && admin.getStatus() == 0 ||
                !passwordEncoder.matches(password, admin.getPassword())) {
            throw new BusinessException(ResultCode.USERNAME_OR_PASSWORD_ERROR);
        }

        String accessToken = JwtUtil.generateAccessToken(admin.getId(), admin.getUsername(), LoginType.ADMIN.name());
        String refreshToken = JwtUtil.generateRefreshToken(admin.getId(), admin.getUsername(), LoginType.ADMIN.name());
        Objects.requireNonNull(refreshToken, "refreshToken must not be null");

        String refreshTokenKey = REFRESH_TOKEN_PREFIX + LoginType.ADMIN.name().toLowerCase(Locale.ROOT) + ":" + admin.getId();
        redisTemplate.opsForValue().set(refreshTokenKey, refreshToken,
                REFRESH_TOKEN_EXPIRE_DAYS, TimeUnit.DAYS);

        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        result.put("refreshToken", refreshToken);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", 7200);

        UserDTO adminDTO = new UserDTO();
        adminDTO.setId(admin.getId());
        adminDTO.setUsername(admin.getUsername());
        adminDTO.setNickname(admin.getNickname());
        adminDTO.setAvatar(admin.getAvatar());
        adminDTO.setEmail(admin.getEmail());
        adminDTO.setBio("ADMIN");
        result.put("user", adminDTO);

        return result;
    }
    
    /**
     * 刷新 Token
     */
    public Map<String, Object> refreshToken(String refreshToken) {
        // 验证刷新令牌
        if (JwtUtil.isTokenExpired(refreshToken)) {
            throw new BusinessException(ResultCode.TOKEN_EXPIRED);
        }
        
        Long userId = JwtUtil.getUserId(refreshToken);
        String username = JwtUtil.getUsername(refreshToken);
        LoginType type = LoginType.from(JwtUtil.getLoginType(refreshToken));
        
        if (userId == null || username == null) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }
        
        // 验证 Redis 中的刷新令牌
        String refreshTokenKey = REFRESH_TOKEN_PREFIX + type.name().toLowerCase(Locale.ROOT) + ":" + userId;
        String storedRefreshToken = redisTemplate.opsForValue().get(refreshTokenKey);
        
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }
        
        // 生成新的访问令牌
        String newAccessToken = JwtUtil.generateAccessToken(userId, username, type.name());
        
        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", newAccessToken);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", 7200);
        
        return result;
    }
    
    /**
     * 登出
     */
    public void logout(Long userId) {
        // 尝试删除两种类型的刷新令牌
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + LoginType.USER.name().toLowerCase(Locale.ROOT) + ":" + userId);
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + LoginType.ADMIN.name().toLowerCase(Locale.ROOT) + ":" + userId);
    }
}



