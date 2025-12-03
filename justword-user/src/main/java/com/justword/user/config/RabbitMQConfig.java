package com.justword.user.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置：用于接收用户事件并同步缓存
 */
@Configuration
public class RabbitMQConfig {

    /**
     * 用户事件 Exchange 名称（与 auth 服务保持一致）
     */
    public static final String USER_EVENT_EXCHANGE = "user.event.exchange";

    /**
     * 用户缓存同步队列名称
     */
    public static final String USER_CACHE_SYNC_QUEUE = "user.cache.sync.queue";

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
     * 创建 Topic Exchange（如果不存在）
     */
    @Bean
    public TopicExchange userEventExchange() {
        return new TopicExchange(USER_EVENT_EXCHANGE, true, false);
    }

    /**
     * 创建用户缓存同步队列
     */
    @Bean
    public Queue userCacheSyncQueue() {
        return QueueBuilder.durable(USER_CACHE_SYNC_QUEUE).build();
    }

    /**
     * 绑定队列到 Exchange：监听所有用户事件（created, updated, deleted）
     */
    @Bean
    public Binding userCacheSyncBinding() {
        return BindingBuilder
                .bind(userCacheSyncQueue())
                .to(userEventExchange())
                .with("user.*"); // 使用通配符匹配所有 user.* 路由键
    }

    /**
     * 使用 Jackson 将消息序列化为 JSON
     */
    @Bean
    public MessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
