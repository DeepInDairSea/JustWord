package com.justword.auth.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置：用于发送用户事件
 */
@Configuration
public class RabbitMQConfig {

    /**
     * 用户事件 Exchange 名称
     */
    public static final String USER_EVENT_EXCHANGE = "user.event.exchange";

    /**
     * 用户创建路由键
     */
    public static final String ROUTING_KEY_USER_CREATED = "user.created";

    /**
     * 用户更新路由键
     */
    public static final String ROUTING_KEY_USER_UPDATED = "user.updated";

    /**
     * 用户删除路由键
     */
    public static final String ROUTING_KEY_USER_DELETED = "user.deleted";

    /**
     * 创建 Topic Exchange
     */
    @Bean
    public TopicExchange userEventExchange() {
        return new TopicExchange(USER_EVENT_EXCHANGE, true, false);
    }

    /**
     * 使用 Jackson 将消息序列化为 JSON
     */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}


















