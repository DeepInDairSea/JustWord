package com.justword.message.controller;

import com.justword.message.entity.Message;
import com.justword.message.service.IMessageService;
import com.justword.message.service.IUserConnectionService;
import jakarta.websocket.server.ServerEndpoint;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.List;

/**
 * WebSocket 消息控制器
 */
@Slf4j
@Controller
@RequiredArgsConstructor
public class WebSocketController {
    
    private final IMessageService messageService;
    private final IUserConnectionService userConnectionService;
    private final SimpMessagingTemplate messagingTemplate;
    
    /**
     * 处理发送消息请求
     * 客户端发送到：/app/message/send
     */
    @MessageMapping("/message/send")
    public void sendMessage(@Payload SendMessageRequest request, Principal principal) {
        try {
            // 从 Principal 获取发送者ID（需要在连接时设置）
            Long senderId = Long.parseLong(principal.getName());
            Long receiverId = request.getReceiverId();
            String content = request.getContent();
            String messageType = request.getMessageType();
            
            // 保存消息到数据库
            Message message = messageService.sendMessage(senderId, receiverId, content, messageType);
            
            // 根据消息的接收者ID决定推送策略：
            // - receiverId == 0 或 null：大厅消息，所有在线用户都能看到（广播到 /topic/hall）
            // - 否则：一对一消息，仅接收者在线时推送到其专属队列
            Long effectiveReceiverId = message.getReceiverId();
            if (effectiveReceiverId == null || effectiveReceiverId == 0L) {
                // 大厅消息：广播
                messagingTemplate.convertAndSend("/topic/hall", message);
                log.debug("广播大厅消息: messageId={}", message.getId());
            } else {
                // 检查接收者是否在线
                if (userConnectionService.isUserOnline(effectiveReceiverId)) {
                    // 如果在线，立即推送消息到：/user/{receiverId}/queue/messages
                    messagingTemplate.convertAndSendToUser(
                            effectiveReceiverId.toString(),
                            "/queue/messages",
                            message
                    );
                    log.debug("实时推送私信: messageId={}, receiverId={}", message.getId(), effectiveReceiverId);
                } else {
                    log.debug("接收者离线，消息已保存: messageId={}, receiverId={}", message.getId(), effectiveReceiverId);
                }
            }
        } catch (Exception e) {
            log.error("发送消息失败", e);
        }
    }
    
    /**
     * 处理用户上线请求
     * 客户端发送到：/app/user/online
     */
    @MessageMapping("/user/online")
    public void userOnline(@Payload UserOnlineRequest request, Principal principal) {
        try {
            Long userId = Long.parseLong(principal.getName());
            String connectionId = request.getConnectionId();
            
            // 记录用户上线
            userConnectionService.userOnline(userId, connectionId);
            
            // 获取未接收的消息并推送
            List<Message> unreceivedMessages = messageService.getUnreceivedMessages(userId);
            if (!unreceivedMessages.isEmpty()) {
                // 批量推送历史消息
                messagingTemplate.convertAndSendToUser(
                        userId.toString(),
                        "/queue/messages",
                        unreceivedMessages
                );
                
                // 标记消息为已送达
                List<Long> messageIds = unreceivedMessages.stream()
                        .map(Message::getId)
                        .toList();
                messageService.markMessagesAsDelivered(messageIds);
                
                log.info("用户上线，推送 {} 条历史消息: userId={}", unreceivedMessages.size(), userId);
            }
        } catch (Exception e) {
            log.error("处理用户上线失败", e);
        }
    }
    
    @Data
    static class SendMessageRequest {
        private Long receiverId;
        private String content;
        private String messageType;
    }
    
    @Data
    static class UserOnlineRequest {
        private String connectionId;
    }
}



