package com.justword.user.service.impl;

import com.justword.user.entity.vo.UserStatisticsVO;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 用户统计数据缓存服务
 * 使用 Redis 缓存统计数据，减少数据库查询
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserStatisticsCacheService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 缓存 key 前缀
    private static final String CACHE_KEY_PREFIX = "user:statistics:";
    
    // 缓存过期时间（秒），默认 10 分钟
    private static final long CACHE_EXPIRE_SECONDS = 600;
    
    /**
     * 从缓存获取统计数据
     */
    public UserStatisticsVO getFromCache(Long userId) {
        try {
            String key = getCacheKey(userId);
            Object cached = redisTemplate.opsForValue().get(key);
            
            if (cached != null) {
                if (cached instanceof UserStatisticsVO) {
                    return (UserStatisticsVO) cached;
                } else if (cached instanceof String) {
                    return objectMapper.readValue((String) cached, UserStatisticsVO.class);
                }
            }
        } catch (Exception e) {
            log.warn("从缓存获取统计数据失败，userId={}, error={}", userId, e.getMessage());
        }
        return null;
    }
    
    /**
     * 将统计数据写入缓存
     */
    public void setToCache(Long userId, UserStatisticsVO statistics) {
        try {
            String key = getCacheKey(userId);
            redisTemplate.opsForValue().set(key, statistics, CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
        } catch (Exception e) {
            log.warn("写入缓存统计数据失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 删除缓存
     */
    public void deleteCache(Long userId) {
        try {
            String key = getCacheKey(userId);
            redisTemplate.delete(key);
        } catch (Exception e) {
            log.warn("删除缓存统计数据失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 获取缓存 key
     */
    private String getCacheKey(Long userId) {
        return CACHE_KEY_PREFIX + userId;
    }
}





