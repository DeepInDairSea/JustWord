package com.justword.message.mq;

import com.justword.message.config.RabbitMQConfig;
import com.justword.message.entity.Message;
import com.justword.message.mapper.MessageMapper;
import com.justword.message.service.IConversationService;
import com.justword.message.service.IMongoMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 消息持久化监听器：从 MQ 中异步消费消息并写入数据库
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessagePersistListener {

    private final MessageMapper messageMapper;
    private final IConversationService conversationService;
    
    @Autowired(required = false)
    private IMongoMessageService mongoMessageService;

    @Transactional(rollbackFor = Exception.class)
    @RabbitListener(queues = RabbitMQConfig.MESSAGE_PERSIST_QUEUE)
    public void handleMessagePersist(Message message) {
        try {
            // 1. 持久化到 MySQL（可选，用于关键消息或元数据）
            messageMapper.insert(message);
            log.debug("消息已持久化到 MySQL: messageId={}, senderId={}, receiverId={}",
                    message.getId(), message.getSenderId(), message.getReceiverId());
            
            // 2. 如果是私信消息，更新会话的 messageId（之前创建会话时 messageId 可能为 null）
            Long receiverId = message.getReceiverId();
            if (receiverId != null && receiverId != 0L) {
                try {
                    // 为发送者更新会话的 messageId
                    conversationService.createOrUpdateConversation(
                            message.getSenderId(), 
                            receiverId, 
                            message.getId(), 
                            message.getContent()
                    );
                    // 为接收者更新会话的 messageId
                    conversationService.createOrUpdateConversation(
                            receiverId, 
                            message.getSenderId(), 
                            message.getId(), 
                            message.getContent()
                    );
                    log.debug("已更新会话的 messageId: messageId={}, senderId={}, receiverId={}",
                            message.getId(), message.getSenderId(), receiverId);
                } catch (Exception convEx) {
                    log.warn("更新会话 messageId 失败: messageId={}, error={}",
                            message.getId(), convEx.getMessage());
                }
            }
            
            // 3. 持久化到 MongoDB（用于历史消息查询）
            if (mongoMessageService != null) {
                try {
                    mongoMessageService.saveMessage(message);
                    log.debug("消息已持久化到 MongoDB: messageId={}", message.getId());
                } catch (Exception mongoEx) {
                    log.warn("MongoDB 持久化失败，但 MySQL 已保存: messageId={}, error={}",
                            message.getId(), mongoEx.getMessage());
                }
            }
        } catch (Exception e) {
            // 允许一定程度的消息丢失：这里仅记录错误，不做重试队列等复杂处理
            log.error("异步持久化消息失败，将丢弃该消息: senderId={}, receiverId={}, error={}",
                    message.getSenderId(), message.getReceiverId(), e.getMessage(), e);
        }
    }
}







