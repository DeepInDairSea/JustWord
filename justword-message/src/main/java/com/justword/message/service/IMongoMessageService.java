package com.justword.message.service;

import com.justword.message.document.MessageDocument;
import com.justword.message.entity.Message;

import java.util.List;

/**
 * MongoDB 消息服务接口
 */
public interface IMongoMessageService {
    
    /**
     * 保存消息到 MongoDB
     */
    MessageDocument saveMessage(Message message);
    
    /**
     * 批量保存消息
     */
    void saveMessages(List<Message> messages);
    
    /**
     * 获取大厅历史消息
     */
    List<MessageDocument> getHallHistory(int limit);
    
    /**
     * 获取用户私信历史
     */
    List<MessageDocument> getUserMessageHistory(Long userId, int limit);
    
    /**
     * 获取会话历史
     */
    List<MessageDocument> getConversationHistory(Long userId1, Long userId2, int limit);
}











