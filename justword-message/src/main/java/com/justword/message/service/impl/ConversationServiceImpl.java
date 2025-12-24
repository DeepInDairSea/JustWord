package com.justword.message.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.message.entity.Conversation;
import com.justword.message.mapper.ConversationMapper;
import com.justword.message.service.IConversationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 会话列表服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConversationServiceImpl extends ServiceImpl<ConversationMapper, Conversation> implements IConversationService {
    
    private final ConversationMapper conversationMapper;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createOrUpdateConversation(Long userId, Long otherUserId, Long messageId, String messageContent) {
        // 检查会话是否存在
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
               .eq(Conversation::getOtherUserId, otherUserId)
               .eq(Conversation::getIsDeleted, 0);
        
        Conversation existing = conversationMapper.selectOne(wrapper);
        
        if (existing != null) {
            // 更新现有会话（允许 messageId 为 null，只更新内容和时间）
            if (messageId != null) {
                conversationMapper.updateLastMessage(userId, otherUserId, messageId, messageContent, LocalDateTime.now());
            } else {
                // messageId 为 null 时，只更新内容和时间，不更新 messageId
                Conversation update = new Conversation();
                update.setLastMessageContent(messageContent != null && messageContent.length() > 500 
                        ? messageContent.substring(0, 500) : messageContent);
                update.setLastMessageTime(LocalDateTime.now());
                update.setUpdateTime(LocalDateTime.now());
                conversationMapper.update(update, wrapper);
            }
        } else {
            // 创建新会话（允许 messageId 为 null）
            Conversation conversation = Conversation.builder()
                    .userId(userId)
                    .otherUserId(otherUserId)
                    .lastMessageId(messageId) // 允许为 null
                    .lastMessageContent(messageContent != null && messageContent.length() > 500 
                            ? messageContent.substring(0, 500) : messageContent)
                    .lastMessageTime(LocalDateTime.now())
                    .unreadCount(0)
                    .isDeleted(0)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();
            conversationMapper.insert(conversation);
        }
    }
    
    @Override
    public List<Conversation> getConversationList(Long userId, Integer limit) {
        return conversationMapper.selectConversationList(userId, limit != null ? limit : 50);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementUnreadCount(Long userId, Long otherUserId) {
        conversationMapper.incrementUnreadCount(userId, otherUserId, 1);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void clearUnreadCount(Long userId, Long otherUserId) {
        conversationMapper.clearUnreadCount(userId, otherUserId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversation(Long userId, Long otherUserId) {
        LambdaQueryWrapper<Conversation> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Conversation::getUserId, userId)
               .eq(Conversation::getOtherUserId, otherUserId);
        
        Conversation conversation = new Conversation();
        conversation.setIsDeleted(1);
        conversation.setUpdateTime(LocalDateTime.now());
        
        conversationMapper.update(conversation, wrapper);
    }
}

