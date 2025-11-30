package com.justword.message.controller;

import com.justword.common.result.Result;
import com.justword.message.entity.Message;
import com.justword.message.service.IMessageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 消息控制器
 */
@Tag(name = "消息管理", description = "消息相关接口")
@RestController
@RequestMapping("/message")
@RequiredArgsConstructor
public class MessageController {
    
    private final IMessageService messageService;
    
    @Operation(summary = "发送消息")
    @PostMapping("/send")
    public Result<Message> sendMessage(
            @RequestHeader(name = "user-id") Long senderId,
            @RequestBody SendMessageRequest request) {
        Message message = messageService.sendMessage(
                senderId,
                request.getReceiverId(),
                request.getContent(),
                request.getMessageType()
        );
        return Result.success(message);
    }
    
    @Operation(summary = "获取未接收的消息")
    @GetMapping("/unreceived")
    public Result<List<Message>> getUnreceivedMessages(
            @RequestHeader(name = "user-id") Long receiverId) {
        List<Message> messages = messageService.getUnreceivedMessages(receiverId);
        return Result.success(messages);
    }
    
    @Operation(summary = "标记消息为已送达")
    @PostMapping("/mark-delivered")
    public Result<?> markMessagesAsDelivered(
            @RequestHeader(name = "user-id") Long userId,
            @RequestBody MarkMessagesRequest request) {
        messageService.markMessagesAsDelivered(request.getMessageIds());
        return Result.success();
    }
    
    @Operation(summary = "标记消息为已读")
    @PostMapping("/mark-read")
    public Result<?> markMessagesAsRead(
            @RequestHeader(name = "user-id") Long userId,
            @RequestBody MarkMessagesRequest request) {
        messageService.markMessagesAsRead(request.getMessageIds());
        return Result.success();
    }
    
    @Operation(summary = "获取会话消息历史")
    @GetMapping("/conversation")
    public Result<List<Message>> getConversationMessages(
            @RequestHeader(name = "user-id") Long userId,
            @RequestParam("otherUserId") Long otherUserId,
            @RequestParam(value = "limit", defaultValue = "50") Integer limit) {
        List<Message> messages = messageService.getConversationMessages(userId, otherUserId, limit);
        return Result.success(messages);
    }
    
    @Operation(summary = "清理过期消息（管理员接口）")
    @PostMapping("/clean-expired")
    public Result<Integer> cleanExpiredMessages() {
        int count = messageService.cleanExpiredMessages();
        return Result.success(count);
    }
    
    @Data
    static class SendMessageRequest {
        private Long receiverId;
        private String content;
        private String messageType;
    }
    
    @Data
    static class MarkMessagesRequest {
        private List<Long> messageIds;
    }
}



