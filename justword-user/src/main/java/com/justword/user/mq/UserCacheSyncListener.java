package com.justword.user.mq;

import com.justword.common.event.UserEvent;
import com.justword.user.config.RabbitMQConfig;
import com.justword.user.entity.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.Duration;

/**
 * 用户缓存同步监听器：接收用户事件并更新 Redis 缓存
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserCacheSyncListener {

    private final RedisTemplate<String, Object> redisTemplate;

    private static final String USER_CACHE_KEY_PREFIX = "justword:user:";
    
    /**
     * 缓存过期时间（秒）：24小时
     */
    private static final long CACHE_EXPIRE_SECONDS = 24 * 60 * 60;

    /**
     * 监听用户事件队列，处理用户创建、更新、删除事件
     */
    @RabbitListener(queues = RabbitMQConfig.USER_CACHE_SYNC_QUEUE)
    public void handleUserEvent(UserEvent event) {
        try {
            if (event == null || event.getUserId() == null) {
                log.warn("收到无效的用户事件: {}", event);
                return;
            }

            String cacheKey = USER_CACHE_KEY_PREFIX + event.getUserId();

            switch (event.getEventType()) {
                case USER_CREATED:
                case USER_UPDATED:
                    // 构建 User 对象并写入缓存
                    User user = buildUserFromEvent(event);
                    if (user != null) {
                        redisTemplate.opsForValue().set(cacheKey, user);
                        // 设置过期时间
                        Duration ttl = Duration.ofSeconds(CACHE_EXPIRE_SECONDS);
                        if (ttl != null) {
                            redisTemplate.expire(cacheKey, ttl);
                        }
                        log.info("同步用户缓存成功: userId={}, eventType={}", event.getUserId(), event.getEventType());
                    }
                    break;

                case USER_DELETED:
                    // 删除缓存
                    redisTemplate.delete(cacheKey);
                    log.info("删除用户缓存成功: userId={}", event.getUserId());
                    break;

                default:
                    log.warn("未知的用户事件类型: {}", event.getEventType());
            }
        } catch (Exception e) {
            // 缓存同步失败不影响主流程，只记录错误日志
            log.error("处理用户事件失败: userId={}, eventType={}, error={}",
                    event != null ? event.getUserId() : null,
                    event != null ? event.getEventType() : null,
                    e.getMessage(), e);
        }
    }

    /**
     * 从事件构建 User 对象
     */
    private User buildUserFromEvent(UserEvent event) {
        User user = new User();
        user.setId(event.getUserId());
        user.setUsername(event.getUsername());
        user.setNickname(event.getNickname());
        user.setAvatar(event.getAvatar());
        user.setEmail(event.getEmail());
        user.setBio(event.getBio());
        // 使用事件发生时间作为创建和更新时间（如果没有更精确的时间）
        LocalDateTime now = event.getOccurredAt() != null ? event.getOccurredAt() : LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        return user;
    }
}

