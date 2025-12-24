package com.justword.message.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置：用于异步持久化消息到数据库
 */
@Configuration
public class RabbitMQConfig {

    /**
     * 消息持久化队列名称
     */
    public static final String MESSAGE_PERSIST_QUEUE = "justword.message.persist.queue";

    @Bean
    public Queue messagePersistQueue() {
        // 持久化队列，允许消息在 Broker 端可靠存储一段时间
        return new Queue(MESSAGE_PERSIST_QUEUE, true);
    }

    /**
     * 使用 Jackson 将消息序列化为 JSON，避免 SimpleMessageConverter 的类型限制
     */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}


