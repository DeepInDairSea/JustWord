package com.justword.message.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.message.config.RabbitMQConfig;
import com.justword.message.entity.Message;
import com.justword.message.mapper.MessageMapper;
import com.justword.message.service.IConversationService;
import com.justword.message.service.IMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;

/**
 * 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements IMessageService {
    
    private final MessageMapper messageMapper;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final IConversationService conversationService;
    
    @Value("${message.retention-days:3}")
    private Integer retentionDays;

    /**
     * 大厅消息在 Redis 中的最大保留数量
     */
    @Value("${message.hall.max-count:500}")
    private Integer hallMaxCount;
    
    /**
     * 大厅消息在 Redis 中的保留时长（小时），设置为较长的时间，避免频繁重置TTL
     */
    @Value("${message.hall.ttl-hours:24}")
    private Long hallTtlHours;
    
    /**
     * 触发清理任务的消息数量阈值（当消息数量超过此值时，触发清理）
     */
    @Value("${message.hall.cleanup-threshold:600}")
    private Integer hallCleanupThreshold;
    
    /**
     * 清理时保留的消息数量（清理后保留此数量的最新消息）
     */
    @Value("${message.hall.keep-count:400}")
    private Integer hallKeepCount;
    
    /**
     * 私聊消息在 Redis 中的最大保留数量
     */
    @Value("${message.private.max-count:200}")
    private Integer privateMaxCount;
    
    /**
     * 私聊消息在 Redis 中的保留时长（小时）
     */
    @Value("${message.private.ttl-hours:24}")
    private Long privateTtlHours;

    private static final String HALL_MESSAGE_KEY = "justword:message:hall";
    private static final String USER_MESSAGE_KEY_PREFIX = "justword:message:user:";
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Message sendMessage(Long senderId, Long receiverId, String content, String messageType) {
        // @ 不再作为私信处理，只是普通文本，用于提示"提到你"
        // 私信只能通过专门的私信接口发送

        Message message = Message.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .content(content)
                .messageType(messageType != null ? messageType : "text")
                .status("sent")
                .createTime(LocalDateTime.now())
                .build();
        
        // 使用 MQ 异步持久化到数据库，允许一定程度的消息丢失
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.MESSAGE_PERSIST_QUEUE, message);
        } catch (Exception e) {
            log.warn("发送消息持久化MQ失败，将仅写入Redis: senderId={}, receiverId={}, error={}",
                    senderId, receiverId, e.getMessage());
        }

        // 将消息写入 Redis，使用优化的过期策略
        try {
            if (receiverId == null || receiverId == 0L) {
                // 大厅消息：写入大厅列表
                redisTemplate.opsForList().rightPush(HALL_MESSAGE_KEY, message);
                
                // 获取当前消息数量
                Long currentSize = redisTemplate.opsForList().size(HALL_MESSAGE_KEY);
                
                // 如果消息数量超过阈值，触发清理任务
                if (currentSize != null && currentSize > hallCleanupThreshold) {
                    // 清理旧消息，只保留最新的 N 条
                    redisTemplate.opsForList().trim(HALL_MESSAGE_KEY, -hallKeepCount, -1);
                    log.debug("大厅消息数量超过阈值 {}，已清理至 {} 条", hallCleanupThreshold, hallKeepCount);
                } else if (currentSize != null && currentSize > hallMaxCount) {
                    // 如果超过最大保留数量，但未达到清理阈值，只限制长度
                    redisTemplate.opsForList().trim(HALL_MESSAGE_KEY, -hallMaxCount, -1);
                }
                
                // 设置较长的 TTL，避免频繁重置（只在 key 不存在或即将过期时设置）
                Long ttl = redisTemplate.getExpire(HALL_MESSAGE_KEY);
                if (ttl == null || ttl < 3600) { // 如果 key 不存在或剩余时间少于1小时，重新设置TTL
                    redisTemplate.expire(HALL_MESSAGE_KEY, Duration.ofHours(hallTtlHours));
                }
            } else {
                // 私聊消息：分别写入接收者和发送者的列表，方便双方都能看到自己的历史
                String receiverKey = USER_MESSAGE_KEY_PREFIX + receiverId;
                String senderKey = USER_MESSAGE_KEY_PREFIX + senderId;

                // 写入接收者列表
                redisTemplate.opsForList().rightPush(receiverKey, message);
                Long receiverSize = redisTemplate.opsForList().size(receiverKey);
                if (receiverSize != null && receiverSize > privateMaxCount) {
                    redisTemplate.opsForList().trim(receiverKey, -privateMaxCount, -1);
                }
                Long receiverTtl = redisTemplate.getExpire(receiverKey);
                if (receiverTtl == null || receiverTtl < 3600) {
                    redisTemplate.expire(receiverKey, Duration.ofHours(privateTtlHours));
                }

                // 写入发送者列表
                redisTemplate.opsForList().rightPush(senderKey, message);
                Long senderSize = redisTemplate.opsForList().size(senderKey);
                if (senderSize != null && senderSize > privateMaxCount) {
                    redisTemplate.opsForList().trim(senderKey, -privateMaxCount, -1);
                }
                Long senderTtl = redisTemplate.getExpire(senderKey);
                if (senderTtl == null || senderTtl < 3600) {
                    redisTemplate.expire(senderKey, Duration.ofHours(privateTtlHours));
                }
                
                // 更新会话列表（异步，避免阻塞）
                try {
                    // 为发送者创建/更新会话
                    conversationService.createOrUpdateConversation(senderId, receiverId, 
                            message.getId(), content);
                    // 为接收者创建/更新会话，并增加未读数
                    conversationService.createOrUpdateConversation(receiverId, senderId, 
                            message.getId(), content);
                    conversationService.incrementUnreadCount(receiverId, senderId);
                } catch (Exception e) {
                    log.warn("更新会话列表失败: senderId={}, receiverId={}, error={}", 
                            senderId, receiverId, e.getMessage());
                }
            }
        } catch (Exception e) {
            log.warn("写入 Redis 消息缓存失败: messageId={}, error={}", message.getId(), e.getMessage());
        }
        
        return message;
    }
    
    @Override
    public List<Message> getUnreceivedMessages(Long receiverId) {
        // 从 Redis 中拉取当前仍未过期的消息（大厅 + 针对该用户的私信）
        // 优化：只拉取最近 50 条，避免全量读取
        List<Message> result = new ArrayList<>();
        try {
            // 大厅消息（receiver_id = 0）- 只取最后 50 条
            List<Object> hallList = redisTemplate.opsForList().range(HALL_MESSAGE_KEY, -50, -1);
            if (hallList != null) {
                for (Object obj : hallList) {
                    if (obj instanceof Message msg) {
                        result.add(msg);
                    }
                }
            }
            // 一对一消息（receiver_id = 当前用户）- 只取最后 50 条
            String userKey = USER_MESSAGE_KEY_PREFIX + receiverId;
            List<Object> userList = redisTemplate.opsForList().range(userKey, -50, -1);
            if (userList != null) {
                for (Object obj : userList) {
                    if (obj instanceof Message msg) {
                        result.add(msg);
                    }
                }
            }
        } catch (Exception e) {
            log.error("从 Redis 拉取未接收消息失败, fallback 到空列表: receiverId={}, error={}", receiverId, e.getMessage());
        }

        // 按时间升序排序
        result.sort(Comparator.comparing(Message::getCreateTime));
        return result;
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markMessagesAsDelivered(List<Long> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        
        // 优化：批量更新，避免逐条查询
        LocalDateTime now = LocalDateTime.now();
        this.lambdaUpdate()
                .in(Message::getId, messageIds)
                .eq(Message::getStatus, "sent")
                .set(Message::getStatus, "delivered")
                .set(Message::getDeliveredTime, now)
                .update();
        
        log.debug("已批量标记 {} 条消息为已送达", messageIds.size());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markMessagesAsRead(List<Long> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        
        // 优化：批量更新，避免逐条查询
        LocalDateTime now = LocalDateTime.now();
        this.lambdaUpdate()
                .in(Message::getId, messageIds)
                .ne(Message::getStatus, "read")
                .set(Message::getStatus, "read")
                .set(Message::getReadTime, now)
                .update();
        
        log.debug("已批量标记 {} 条消息为已读", messageIds.size());
    }
    
    @Override
    public List<Message> getConversationMessages(Long userId1, Long userId2, Integer limit) {
        if (limit == null || limit <= 0) {
            limit = 50; // 默认50条
        }
        return messageMapper.selectConversationMessages(userId1, userId2, limit);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanExpiredMessages() {
        LocalDateTime expireTime = LocalDateTime.now().minusDays(retentionDays);
        int count = messageMapper.deleteExpiredMessages(expireTime);
        log.info("已清理 {} 条过期消息", count);
        return count;
    }
}



