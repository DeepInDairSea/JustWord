package com.justword.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.dto.UserDTO;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.user.entity.User;
import com.justword.user.entity.vo.UserProfileVO;
import com.justword.user.mapper.UserFollowMapper;
import com.justword.user.mapper.UserMapper;
import com.justword.user.service.IUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    @Autowired
    private  UserMapper userMapper;

    @Autowired
    private UserFollowMapper followMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String USER_CACHE_KEY_PREFIX = "justword:user:";

    /**
     * 根据ID获取用户信息
     */
    public UserDTO getUserById(Long id) {
        // 先从 Redis 缓存中获取
        String cacheKey = USER_CACHE_KEY_PREFIX + id;
        User user = (User) redisTemplate.opsForValue().get(cacheKey);
        if (user == null) {
            user = userMapper.selectById(id);
            if (user == null) {
                throw new BusinessException(ResultCode.USER_NOT_FOUND);
            }
            // 写入缓存，使用默认过期策略（可根据需要增加 TTL）
            redisTemplate.opsForValue().set(cacheKey, user);
        }

        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return userDTO;
    }

    /**
     * 根据用户名获取用户信息
     */
    public UserDTO getUserByUsername(String username) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        UserDTO userDTO = new UserDTO();
        BeanUtils.copyProperties(user, userDTO);
        return userDTO;
    }

    /**
     * 更新用户信息
     */
    @Transactional(rollbackFor = Exception.class)
    public UserDTO updateUser(Long userId, UserDTO userDTO) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_FOUND);
        }

        // 更新允许修改的字段
        if (userDTO.getNickname() != null) {
            user.setNickname(userDTO.getNickname());
        }
        if (userDTO.getAvatar() != null) {
            user.setAvatar(userDTO.getAvatar());
        }
        if (userDTO.getEmail() != null) {
            user.setEmail(userDTO.getEmail());
        }
        if (userDTO.getBio() != null) {
            user.setBio(userDTO.getBio());
        }
        user.setUpdateTime(java.time.LocalDateTime.now());

        userMapper.updateById(user);
        // 更新缓存
        String cacheKey = USER_CACHE_KEY_PREFIX + userId;
        redisTemplate.opsForValue().set(cacheKey, user);

        UserDTO result = new UserDTO();
        BeanUtils.copyProperties(user, result);
        return result;
    }


    @Override
    public UserProfileVO getUserProfile(Long userId) {
        String cacheKey = USER_CACHE_KEY_PREFIX + userId;
        User entity = (User) redisTemplate.opsForValue().get(cacheKey);
        if (entity == null) {
            entity = userMapper.selectById(userId);
            if (entity != null) {
                redisTemplate.opsForValue().set(cacheKey, entity);
            }
        }
        if (entity == null) {
            throw new BusinessException("用户不存在");
        }
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
//        Long currentUserId = (Long)request.getAttribute("user-id");
        String userIdStr = request.getHeader("user-id");
        Long currentUserId = Long.parseLong(userIdStr);
//        Long currentUserId = authContext.getCurrentUserId();
        boolean isFollowing = currentUserId != null
                && !currentUserId.equals(userId)
                && followMapper.exists(currentUserId, userId);
        return UserProfileVO.from(entity, isFollowing);
    }

    @Override
    public void followUser(Long targetUserId) {
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
//        Long currentUserId = (Long)request.getAttribute("user-id");
        String userIdStr = request.getHeader("user-id");
        Long currentUserId = Long.parseLong(userIdStr);
//        Long currentUserId = authContext.getCurrentUserId();
        if (currentUserId.equals(targetUserId)) {
            throw new BusinessException("不能关注自己");
        }
        followMapper.follow(currentUserId, targetUserId);
    }

    @Override
    public void unfollowUser(Long targetUserId) {
//        Long currentUserId = authContext.getCurrentUserId();
        ServletRequestAttributes requestAttributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
//        Long currentUserId = (Long)request.getAttribute("user-id");
        String userIdStr = request.getHeader("user-id");
        Long currentUserId = Long.parseLong(userIdStr);
        followMapper.unfollow(currentUserId, targetUserId);
    }

    @Override
    public List<UserProfileVO> batchGetUserProfiles(List<Long> userIds, Long currentUserId) {
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<User> users = userMapper.selectBatchIds(userIds);
        List<UserProfileVO> result = new ArrayList<>(users.size());
        for (User entity : users) {
            if (entity == null) {
                continue;
            }
            Long targetId = entity.getId();
            boolean isFollowing = false;
            if (currentUserId != null
                    && !currentUserId.equals(targetId)) {
                isFollowing = followMapper.exists(currentUserId, targetId);
            }
            result.add(UserProfileVO.from(entity, isFollowing));
        }
        return result;
    }
    
    /**
     * 批量获取用户基本信息（UserDTO）
     */
    public List<UserDTO> batchGetUsers(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<User> users = userMapper.selectBatchIds(userIds);
        List<UserDTO> result = new ArrayList<>(users.size());
        for (User entity : users) {
            if (entity == null) {
                continue;
            }
            UserDTO userDTO = new UserDTO();
            BeanUtils.copyProperties(entity, userDTO);
            userDTO.setPassword(null); // 不返回密码
            result.add(userDTO);
        }
        return result;
    }
}
