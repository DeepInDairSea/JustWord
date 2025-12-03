package com.justword.message.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket 配置
 */
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {
    
    @Value("${message.websocket.path:/ws/message}")
    private String websocketPath;
    
    @Value("${message.websocket.allowed-origins:*}")
    private String allowedOrigins;

    private final WebSocketSecurityConfig webSocketSecurityConfig;
    
    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // 启用简单的消息代理，用于向客户端发送消息
        // 客户端订阅路径：/user/{userId}/queue/messages
        config.enableSimpleBroker("/queue", "/topic");
        // 客户端发送消息的前缀：/app
        config.setApplicationDestinationPrefixes("/app");
        // 用户目标前缀：/user
        config.setUserDestinationPrefix("/user");
    }
    
    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // 注册 WebSocket 端点
        registry.addEndpoint(websocketPath)
                .setAllowedOriginPatterns(allowedOrigins)
                .withSockJS(); // 启用 SockJS 支持，提供降级方案
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(webSocketSecurityConfig);
    }
}



