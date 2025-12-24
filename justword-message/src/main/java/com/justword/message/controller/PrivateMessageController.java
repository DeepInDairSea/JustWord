package com.justword.message.controller;

import com.justword.common.result.Result;
import com.justword.message.entity.Conversation;
import com.justword.message.entity.Message;
import com.justword.message.service.IConversationService;
import com.justword.message.service.IMessageService;
import com.justword.message.service.IUserConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 私信控制器（用于用户主页）
 */
@Slf4j
@Tag(name = "私信管理", description = "私信相关接口")
@RestController
@RequestMapping("/message/private")
@RequiredArgsConstructor
public class PrivateMessageController {
    
    private final IMessageService messageService;
    private final IConversationService conversationService;
    private final SimpMessagingTemplate messagingTemplate;
    private final IUserConnectionService userConnectionService;
    
    @Operation(summary = "发送私信")
    @PostMapping("/send")
    public Result<Message> sendPrivateMessage(
            @RequestHeader("X-User-Id") Long senderId,
            @RequestBody SendPrivateMessageRequest request) {
        Message message = messageService.sendMessage(
                senderId,
                request.getReceiverId(),
                request.getContent(),
                request.getMessageType() != null ? request.getMessageType() : "text"
        );
        
        // 通过 WebSocket 实时推送给接收者（如果在线）
        Long receiverId = message.getReceiverId();
        if (receiverId != null && receiverId != 0L) {
            if (userConnectionService.isUserOnline(receiverId)) {
                String receiverIdStr = String.valueOf(receiverId);
                messagingTemplate.convertAndSendToUser(
                        receiverIdStr,
                        "/queue/messages",
                        message
                );
                log.debug("实时推送私信: messageId={}, receiverId={}", message.getId(), receiverId);
            }
        }
        
        return Result.success(message);
    }
    
    @Operation(summary = "获取会话列表（最近聊天的人）")
    @GetMapping("/conversations")
    public Result<List<Conversation>> getConversationList(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam(value = "limit", defaultValue = "20") Integer limit) {
        List<Conversation> conversations = conversationService.getConversationList(userId, limit);
        return Result.success(conversations);
    }
    
    @Operation(summary = "获取与指定用户的消息历史")
    @GetMapping("/history")
    public Result<List<Message>> getMessageHistory(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam("otherUserId") Long otherUserId,
            @RequestParam(value = "limit", defaultValue = "50") Integer limit) {
        // 清零未读数
        conversationService.clearUnreadCount(userId, otherUserId);
        
        // 获取消息历史
        List<Message> messages = messageService.getConversationMessages(userId, otherUserId, limit);
        return Result.success(messages);
    }
    
    @Operation(summary = "标记消息为已读")
    @PostMapping("/mark-read")
    public Result<?> markMessagesAsRead(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam("otherUserId") Long otherUserId,
            @RequestBody MarkMessagesRequest request) {
        messageService.markMessagesAsRead(request.getMessageIds());
        // 清零未读数
        conversationService.clearUnreadCount(userId, otherUserId);
        return Result.success();
    }
    
    @Operation(summary = "删除会话")
    @DeleteMapping("/conversation")
    public Result<?> deleteConversation(
            @RequestHeader("X-User-Id") Long userId,
            @RequestParam("otherUserId") Long otherUserId) {
        conversationService.deleteConversation(userId, otherUserId);
        return Result.success();
    }
    
    @Data
    static class SendPrivateMessageRequest {
        private Long receiverId;
        private String content;
        private String messageType;
    }
    
    @Data
    static class MarkMessagesRequest {
        private List<Long> messageIds;
    }
}

