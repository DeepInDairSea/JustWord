package com.justword.message.service.impl;

import com.justword.message.document.MessageDocument;
import com.justword.message.entity.Message;
import com.justword.message.repository.MessageRepository;
import com.justword.message.service.IMongoMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * MongoDB 消息服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MongoMessageServiceImpl implements IMongoMessageService {
    
    private final MessageRepository messageRepository;
    
    // 查询最近 30 天的消息
    private static final int QUERY_DAYS = 30;
    
    @Override
    public MessageDocument saveMessage(Message message) {
        MessageDocument doc = convertToDocument(message);
        return messageRepository.save(doc);
    }
    
    @Override
    public void saveMessages(List<Message> messages) {
        List<MessageDocument> docs = messages.stream()
                .map(this::convertToDocument)
                .collect(Collectors.toList());
        messageRepository.saveAll(docs);
    }
    
    @Override
    public List<MessageDocument> getHallHistory(int limit) {
        LocalDateTime since = LocalDateTime.now().minusDays(QUERY_DAYS);
        PageRequest pageRequest = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createTime"));
        return messageRepository.findHallMessages(since, pageRequest);
    }
    
    @Override
    public List<MessageDocument> getUserMessageHistory(Long userId, int limit) {
        LocalDateTime since = LocalDateTime.now().minusDays(QUERY_DAYS);
        PageRequest pageRequest = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createTime"));
        return messageRepository.findUserMessages(userId, since, pageRequest);
    }
    
    @Override
    public List<MessageDocument> getConversationHistory(Long userId1, Long userId2, int limit) {
        LocalDateTime since = LocalDateTime.now().minusDays(QUERY_DAYS);
        PageRequest pageRequest = PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createTime"));
        return messageRepository.findConversationMessages(userId1, userId2, since, pageRequest);
    }
    
    private MessageDocument convertToDocument(Message message) {
        return MessageDocument.builder()
                .id(message.getId() != null ? message.getId().toString() : null)
                .senderId(message.getSenderId())
                .senderNickname(message.getSenderNickname())
                .senderAvatar(message.getSenderAvatar())
                .receiverId(message.getReceiverId())
                .content(message.getContent())
                .messageType(message.getMessageType())
                .status(message.getStatus())
                .createTime(message.getCreateTime())
                .deliveredTime(message.getDeliveredTime())
                .readTime(message.getReadTime())
                .build();
    }
}











