package com.justword.message.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.message.config.RabbitMQConfig;
import com.justword.message.entity.Message;
import com.justword.message.mapper.MessageMapper;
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
    
    @Value("${message.retention-days:3}")
    private Integer retentionDays;

    /**
     * 只言大厅和私聊消息在 Redis 中的保留时长（小时）
     */
    private static final long MESSAGE_TTL_HOURS = 3L;

    private static final String HALL_MESSAGE_KEY = "justword:message:hall";
    private static final String USER_MESSAGE_KEY_PREFIX = "justword:message:user:";
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Message sendMessage(Long senderId, Long receiverId, String content, String messageType) {
        // 支持 @某人ID 的一对一私聊语法：形如 "@123 内容..."
        Long effectiveReceiverId = receiverId;
        String effectiveContent = content;
        if (content != null) {
            String trimmed = content.trim();
            // 简单解析：以 @ 开头，后面紧跟数字和分隔符（空格、冒号等）
            if (trimmed.startsWith("@")) {
                int i = 1;
                StringBuilder sb = new StringBuilder();
                while (i < trimmed.length() && Character.isDigit(trimmed.charAt(i))) {
                    sb.append(trimmed.charAt(i));
                    i++;
                }
                if (sb.length() > 0) {
                    try {
                        effectiveReceiverId = Long.parseLong(sb.toString());
                        // 跳过后续的分隔符（空格、冒号等），取真正的消息内容
                        while (i < trimmed.length() && Character.isWhitespace(trimmed.charAt(i)) || trimmed.charAt(i) == ':' || trimmed.charAt(i) == '：') {
                            i++;
                        }
                        effectiveContent = trimmed.substring(i).trim();
                    } catch (NumberFormatException ignored) {
                        // 如果解析失败，则按原内容处理为大厅消息
                    }
                }
            }
        }

        Message message = Message.builder()
                .senderId(senderId)
                .receiverId(effectiveReceiverId)
                .content(effectiveContent)
                .messageType(messageType != null ? messageType : "text")
                .status("sent")
                .createTime(LocalDateTime.now())
                .build();
        
        // 使用 MQ 异步持久化到数据库，允许一定程度的消息丢失
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.MESSAGE_PERSIST_QUEUE, message);
        } catch (Exception e) {
            log.warn("发送消息持久化MQ失败，将仅写入Redis: senderId={}, receiverId={}, error={}",
                    senderId, effectiveReceiverId, e.getMessage());
        }

        // 将消息写入 Redis，设置 3 小时 TTL
        try {
            if (effectiveReceiverId == null || effectiveReceiverId == 0L) {
                // 大厅消息：写入大厅列表
                redisTemplate.opsForList().rightPush(HALL_MESSAGE_KEY, message);
                redisTemplate.expire(HALL_MESSAGE_KEY, Duration.ofHours(MESSAGE_TTL_HOURS));
            } else {
                // 私聊消息：分别写入接收者和发送者的列表，方便双方都能看到自己的历史
                String receiverKey = USER_MESSAGE_KEY_PREFIX + effectiveReceiverId;
                String senderKey = USER_MESSAGE_KEY_PREFIX + senderId;

                redisTemplate.opsForList().rightPush(receiverKey, message);
                redisTemplate.expire(receiverKey, Duration.ofHours(MESSAGE_TTL_HOURS));

                redisTemplate.opsForList().rightPush(senderKey, message);
                redisTemplate.expire(senderKey, Duration.ofHours(MESSAGE_TTL_HOURS));
            }
        } catch (Exception e) {
            log.warn("写入 Redis 消息缓存失败: messageId={}, error={}", message.getId(), e.getMessage());
        }
        
        return message;
    }
    
    @Override
    public List<Message> getUnreceivedMessages(Long receiverId) {
        // 从 Redis 中拉取当前仍未过期的消息（大厅 + 针对该用户的私信）
        List<Message> result = new ArrayList<>();
        try {
            // 大厅消息（receiver_id = 0）
            List<Object> hallList = redisTemplate.opsForList().range(HALL_MESSAGE_KEY, 0, -1);
            if (hallList != null) {
                for (Object obj : hallList) {
                    if (obj instanceof Message msg) {
                        result.add(msg);
                    }
                }
            }
            // 一对一消息（receiver_id = 当前用户）
            String userKey = USER_MESSAGE_KEY_PREFIX + receiverId;
            List<Object> userList = redisTemplate.opsForList().range(userKey, 0, -1);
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
        
        LocalDateTime now = LocalDateTime.now();
        for (Long messageId : messageIds) {
            Message message = messageMapper.selectById(messageId);
            if (message != null && "sent".equals(message.getStatus())) {
                message.setStatus("delivered");
                message.setDeliveredTime(now);
                messageMapper.updateById(message);
            }
        }
        log.debug("已标记 {} 条消息为已送达", messageIds.size());
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markMessagesAsRead(List<Long> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        for (Long messageId : messageIds) {
            Message message = messageMapper.selectById(messageId);
            if (message != null && !"read".equals(message.getStatus())) {
                message.setStatus("read");
                message.setReadTime(now);
                messageMapper.updateById(message);
            }
        }
        log.debug("已标记 {} 条消息为已读", messageIds.size());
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



