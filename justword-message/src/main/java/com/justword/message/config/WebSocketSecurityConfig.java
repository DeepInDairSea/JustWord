package com.justword.message.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

import java.security.Principal;

/**
 * WebSocket 安全配置（用于验证连接时的用户身份）
 * 注意：这里简化处理，实际应该验证 JWT token
 */
@Slf4j
@Component
public class WebSocketSecurityConfig implements ChannelInterceptor {
    
    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        
        if (accessor != null && StompCommand.CONNECT.equals(accessor.getCommand())) {
            // 从请求头获取用户ID（实际应该从 JWT token 中解析）
            String userId = accessor.getFirstNativeHeader("user-id");
            if (userId != null) {
                // 创建 Principal 对象，用于后续消息处理中识别用户
                Principal principal = () -> userId;
                accessor.setUser(principal);
                log.info("WebSocket 连接认证: userId={}", userId);
            } else {
                log.warn("WebSocket 连接缺少用户ID");
            }
        }
        
        return message;
    }
}

