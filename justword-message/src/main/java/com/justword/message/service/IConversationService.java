package com.justword.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.message.entity.Conversation;

import java.util.List;

/**
 * 会话列表服务接口
 */
public interface IConversationService extends IService<Conversation> {
    
    /**
     * 创建或更新会话（发送消息时调用）
     */
    void createOrUpdateConversation(Long userId, Long otherUserId, Long messageId, String messageContent);
    
    /**
     * 获取用户的会话列表
     */
    List<Conversation> getConversationList(Long userId, Integer limit);
    
    /**
     * 增加未读消息数
     */
    void incrementUnreadCount(Long userId, Long otherUserId);
    
    /**
     * 清零未读消息数（打开会话时调用）
     */
    void clearUnreadCount(Long userId, Long otherUserId);
    
    /**
     * 删除会话（软删除）
     */
    void deleteConversation(Long userId, Long otherUserId);
}

