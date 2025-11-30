package com.justword.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.message.entity.UserConnection;
import com.justword.message.mapper.UserConnectionMapper;
import com.justword.message.service.IUserConnectionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/**
 * 用户连接服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserConnectionServiceImpl extends ServiceImpl<UserConnectionMapper, UserConnection> implements IUserConnectionService {
    
    private final UserConnectionMapper userConnectionMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    
    private static final String REDIS_KEY_ONLINE_USER = "message:online:user:";
    private static final String REDIS_KEY_CONNECTION = "message:connection:";
    private static final int REDIS_EXPIRE_HOURS = 24; // Redis 缓存过期时间（小时）
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void userOnline(Long userId, String connectionId) {
        // 查询是否已有连接记录
        UserConnection existing = userConnectionMapper.selectByUserId(userId);
        
        LocalDateTime now = LocalDateTime.now();
        if (existing != null) {
            // 更新现有记录
            existing.setConnectionId(connectionId);
            existing.setOnlineStatus("online");
            existing.setLastActiveTime(now);
            userConnectionMapper.updateById(existing);
        } else {
            // 创建新记录
            UserConnection connection = UserConnection.builder()
                    .userId(userId)
                    .connectionId(connectionId)
                    .onlineStatus("online")
                    .lastActiveTime(now)
                    .createTime(now)
                    .build();
            userConnectionMapper.insert(connection);
        }
        
        // 更新 Redis 缓存
        redisTemplate.opsForValue().set(REDIS_KEY_ONLINE_USER + userId, connectionId, REDIS_EXPIRE_HOURS, TimeUnit.HOURS);
        redisTemplate.opsForValue().set(REDIS_KEY_CONNECTION + connectionId, userId, REDIS_EXPIRE_HOURS, TimeUnit.HOURS);
        
        log.debug("用户上线: userId={}, connectionId={}", userId, connectionId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void userOffline(Long userId) {
        // 更新数据库状态
        LambdaUpdateWrapper<UserConnection> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(UserConnection::getUserId, userId)
                .set(UserConnection::getOnlineStatus, "offline");
        userConnectionMapper.update(null, updateWrapper);
        
        // 清除 Redis 缓存
        String connectionId = (String) redisTemplate.opsForValue().get(REDIS_KEY_ONLINE_USER + userId);
        if (connectionId != null) {
            redisTemplate.delete(REDIS_KEY_CONNECTION + connectionId);
        }
        redisTemplate.delete(REDIS_KEY_ONLINE_USER + userId);
        
        log.debug("用户下线: userId={}", userId);
    }
    
    @Override
    public void updateLastActiveTime(Long userId) {
        LambdaUpdateWrapper<UserConnection> updateWrapper = new LambdaUpdateWrapper<>();
        updateWrapper.eq(UserConnection::getUserId, userId)
                .set(UserConnection::getLastActiveTime, LocalDateTime.now());
        userConnectionMapper.update(null, updateWrapper);
    }
    
    @Override
    public boolean isUserOnline(Long userId) {
        // 先从 Redis 查询（快速）
        String connectionId = (String) redisTemplate.opsForValue().get(REDIS_KEY_ONLINE_USER + userId);
        if (connectionId != null) {
            return true;
        }
        
        // Redis 中没有，查询数据库
        UserConnection connection = userConnectionMapper.selectByUserId(userId);
        if (connection != null && "online".equals(connection.getOnlineStatus())) {
            // 更新 Redis 缓存
            redisTemplate.opsForValue().set(REDIS_KEY_ONLINE_USER + userId, connection.getConnectionId(), 
                    REDIS_EXPIRE_HOURS, TimeUnit.HOURS);
            return true;
        }
        
        return false;
    }
    
    @Override
    public String getConnectionId(Long userId) {
        // 先从 Redis 查询
        String connectionId = (String) redisTemplate.opsForValue().get(REDIS_KEY_ONLINE_USER + userId);
        if (connectionId != null) {
            return connectionId;
        }
        
        // Redis 中没有，查询数据库
        UserConnection connection = userConnectionMapper.selectByUserId(userId);
        if (connection != null && "online".equals(connection.getOnlineStatus())) {
            // 更新 Redis 缓存
            redisTemplate.opsForValue().set(REDIS_KEY_ONLINE_USER + userId, connection.getConnectionId(), 
                    REDIS_EXPIRE_HOURS, TimeUnit.HOURS);
            return connection.getConnectionId();
        }
        
        return null;
    }
}



