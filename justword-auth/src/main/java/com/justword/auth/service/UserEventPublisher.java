package com.justword.auth.service;

import com.justword.auth.config.RabbitMQConfig;
import com.justword.common.event.UserEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户事件发布服务：负责发送用户相关事件到 MQ
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发送用户创建事件
     */
    public void publishUserCreated(Long userId, String username, String nickname, String avatar, String email, String bio) {
        try {
            UserEvent event = UserEvent.builder()
                    .eventType(UserEvent.EventType.USER_CREATED)
                    .userId(userId)
                    .username(username)
                    .nickname(nickname)
                    .avatar(avatar)
                    .email(email)
                    .bio(bio)
                    .occurredAt(LocalDateTime.now())
                    .build();
            
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.USER_EVENT_EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY_USER_CREATED,
                    event
            );
            log.info("发送用户创建事件成功: userId={}, username={}", userId, username);
        } catch (Exception e) {
            // 事件发送失败不影响主流程，只记录日志
            log.warn("发送用户创建事件失败: userId={}, error={}", userId, e.getMessage());
        }
    }

    /**
     * 发送用户更新事件
     */
    public void publishUserUpdated(Long userId, String username, String nickname, String avatar, String email, String bio) {
        try {
            UserEvent event = UserEvent.builder()
                    .eventType(UserEvent.EventType.USER_UPDATED)
                    .userId(userId)
                    .username(username)
                    .nickname(nickname)
                    .avatar(avatar)
                    .email(email)
                    .bio(bio)
                    .occurredAt(LocalDateTime.now())
                    .build();
            
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.USER_EVENT_EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY_USER_UPDATED,
                    event
            );
            log.info("发送用户更新事件成功: userId={}, username={}", userId, username);
        } catch (Exception e) {
            log.warn("发送用户更新事件失败: userId={}, error={}", userId, e.getMessage());
        }
    }

    /**
     * 发送用户删除事件（预留）
     */
    public void publishUserDeleted(Long userId) {
        try {
            UserEvent event = UserEvent.builder()
                    .eventType(UserEvent.EventType.USER_DELETED)
                    .userId(userId)
                    .occurredAt(LocalDateTime.now())
                    .build();
            
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.USER_EVENT_EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY_USER_DELETED,
                    event
            );
            log.info("发送用户删除事件成功: userId={}", userId);
        } catch (Exception e) {
            log.warn("发送用户删除事件失败: userId={}, error={}", userId, e.getMessage());
        }
    }
}


















