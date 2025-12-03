package com.justword.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.justword.auth.entity.User;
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
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 认证服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final UserMapper userMapper;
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
    public Map<String, Object> login(String username, String password) {
//        RequestAttributes requestAttributes = RequestContextHolder.getRequestAttributes();
        // 获取当前请求上下文
//        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        //将user-id取出，存入到
        // 查询用户
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(queryWrapper);

        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new BusinessException(ResultCode.USERNAME_OR_PASSWORD_ERROR);
        }
        
        // 生成 Token
        String accessToken = JwtUtil.generateAccessToken(user.getId(), user.getUsername());
        String refreshToken = JwtUtil.generateRefreshToken(user.getId(), user.getUsername());
        
        // 存储刷新令牌到 Redis
        String refreshTokenKey = REFRESH_TOKEN_PREFIX + user.getId();
        redisTemplate.opsForValue().set(refreshTokenKey, refreshToken, 
                REFRESH_TOKEN_EXPIRE_DAYS, TimeUnit.DAYS);
        
        // 返回结果
        Map<String, Object> result = new HashMap<>();
        result.put("accessToken", accessToken);
        result.put("refreshToken", refreshToken);
        result.put("tokenType", "Bearer");
        result.put("expiresIn", 7200); // 2小时
        
        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        userDTO.setPassword(null); // 不返回密码
        result.put("user", userDTO);

        // 发送用户更新事件到 MQ（登录时可能会触发缓存预热）
        // 注意：这里主要是为了预热缓存，如果缓存已存在则不会重复写入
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
        
        if (userId == null || username == null) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }
        
        // 验证 Redis 中的刷新令牌
        String refreshTokenKey = REFRESH_TOKEN_PREFIX + userId;
        String storedRefreshToken = redisTemplate.opsForValue().get(refreshTokenKey);
        
        if (storedRefreshToken == null || !storedRefreshToken.equals(refreshToken)) {
            throw new BusinessException(ResultCode.TOKEN_INVALID);
        }
        
        // 生成新的访问令牌
        String newAccessToken = JwtUtil.generateAccessToken(userId, username);
        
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
        // 删除刷新令牌
        String refreshTokenKey = REFRESH_TOKEN_PREFIX + userId;
        redisTemplate.delete(refreshTokenKey);
    }
}



