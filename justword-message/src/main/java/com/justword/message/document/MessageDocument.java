package com.justword.message.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * MongoDB 消息文档
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "messages")
@CompoundIndexes({
    @CompoundIndex(name = "sender_receiver_time", def = "{'senderId': 1, 'receiverId': 1, 'createTime': -1}"),
    @CompoundIndex(name = "receiver_time", def = "{'receiverId': 1, 'createTime': -1}")
})
public class MessageDocument {
    
    @Id
    private String id;
    
    @Indexed
    private Long senderId;
    
    private String senderNickname;
    
    private String senderAvatar;
    
    @Indexed
    private Long receiverId;
    
    private String content;
    
    private String messageType;
    
    private String status;
    
    @Indexed
    private LocalDateTime createTime;
    
    private LocalDateTime deliveredTime;
    
    private LocalDateTime readTime;
}











