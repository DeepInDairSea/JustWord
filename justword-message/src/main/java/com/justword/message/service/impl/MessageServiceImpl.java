package com.justword.message.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.message.entity.Message;
import com.justword.message.mapper.MessageMapper;
import com.justword.message.service.IMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageServiceImpl extends ServiceImpl<MessageMapper, Message> implements IMessageService {
    
    private final MessageMapper messageMapper;
    
    @Value("${message.retention-days:3}")
    private Integer retentionDays;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Message sendMessage(Long senderId, Long receiverId, String content, String messageType) {
        Message message = Message.builder()
                .senderId(senderId)
                .receiverId(receiverId)
                .content(content)
                .messageType(messageType != null ? messageType : "text")
                .status("sent")
                .createTime(LocalDateTime.now())
                .build();
        
        messageMapper.insert(message);
        log.debug("消息已发送: senderId={}, receiverId={}, messageId={}", senderId, receiverId, message.getId());
        
        return message;
    }
    
    @Override
    public List<Message> getUnreceivedMessages(Long receiverId) {
        // 计算保留时间范围（当前时间往前推N天）
        LocalDateTime startTime = LocalDateTime.now().minusDays(retentionDays);
        
        return messageMapper.selectUnreceivedMessages(receiverId, "sent", startTime);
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



