package com.justword.message.repository;

import com.justword.message.document.MessageDocument;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MongoDB 消息仓库
 */
@Repository
public interface MessageRepository extends MongoRepository<MessageDocument, String> {
    
    /**
     * 查询大厅消息（receiverId = 0）
     */
    @Query("{ 'receiverId': 0, 'createTime': { $gte: ?0 } }")
    List<MessageDocument> findHallMessages(LocalDateTime since, Pageable pageable);
    
    /**
     * 查询用户的私信消息
     */
    @Query("{ 'receiverId': ?0, 'createTime': { $gte: ?1 } }")
    List<MessageDocument> findUserMessages(Long receiverId, LocalDateTime since, Pageable pageable);
    
    /**
     * 查询两个用户之间的会话消息
     */
    @Query("{ $or: [ " +
           "{ 'senderId': ?0, 'receiverId': ?1 }, " +
           "{ 'senderId': ?1, 'receiverId': ?0 } " +
           "], 'createTime': { $gte: ?2 } }")
    List<MessageDocument> findConversationMessages(Long userId1, Long userId2, LocalDateTime since, Pageable pageable);
    
    /**
     * 删除过期消息
     */
    void deleteByCreateTimeBefore(LocalDateTime expireTime);
}











