package com.justword.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.message.entity.Message;

import java.util.List;

/**
 * 消息服务接口
 */
public interface IMessageService extends IService<Message> {
    
    /**
     * 发送消息
     * @param senderId 发送者ID
     * @param receiverId 接收者ID
     * @param content 消息内容
     * @param messageType 消息类型
     * @return 消息对象
     */
    Message sendMessage(Long senderId, Long receiverId, String content, String messageType);
    
    /**
     * 获取用户未接收的消息（最近N天内）
     * @param receiverId 接收者ID
     * @return 消息列表
     */
    List<Message> getUnreceivedMessages(Long receiverId);
    
    /**
     * 标记消息为已送达
     * @param messageIds 消息ID列表
     */
    void markMessagesAsDelivered(List<Long> messageIds);
    
    /**
     * 标记消息为已读
     * @param messageIds 消息ID列表
     */
    void markMessagesAsRead(List<Long> messageIds);
    
    /**
     * 获取两个用户之间的消息历史
     * @param userId1 用户1 ID
     * @param userId2 用户2 ID
     * @param limit 限制数量
     * @return 消息列表
     */
    List<Message> getConversationMessages(Long userId1, Long userId2, Integer limit);
    
    /**
     * 清理过期消息
     * @return 清理数量
     */
    int cleanExpiredMessages();
}



