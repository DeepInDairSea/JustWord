package com.justword.content.config;

import com.justword.content.entity.constants.RabbitMqConstantsInterface;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ 配置
 */
@Configuration
public class RabbitMQConfig {

    //收藏数量交换机
    @Bean
    public Exchange viewFavoriteCountExchange() {
        return ExchangeBuilder.fanoutExchange(RabbitMqConstantsInterface.VIEW_FAVORITE_EXCHANGE_NAME).durable(true).build();
    }
    
    @Bean
    public Queue viewFavoritCountQueue() {
        return new Queue(RabbitMqConstantsInterface.VIEW_FAVORITE_COUNT_QUEUE, true);
    }

    @Bean
    public Binding viewFavoritCountBinding() {
        return BindingBuilder.bind(viewFavoritCountQueue()).to(viewFavoriteCountExchange()).with(RabbitMqConstantsInterface.VIEW_FAVORITE_ROUTING_KEY).noargs();         // 路由键
    }

    //点赞数量交换机
    @Bean
    public Exchange viewLikeCountExchange() {
        return ExchangeBuilder.fanoutExchange(RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME).durable(true).build();
    }

    @Bean
    public Queue viewLikeCountQueue() {
        return new Queue(RabbitMqConstantsInterface.VIEW_LIKE_COUNT_QUEUE, true);
    }

    @Bean
    public Binding viewLikeCountBinding() {
        return BindingBuilder.bind(viewLikeCountQueue()).to(viewLikeCountExchange()).with(RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY).noargs();         // 路由键
    }

    // Elasticsearch 同步交换机
    @Bean
    public Exchange esSyncExchange() {
        return ExchangeBuilder.fanoutExchange(RabbitMqConstantsInterface.ES_SYNC_EXCHANGE_NAME).durable(true).build();
    }

    @Bean
    public Queue esSyncQueue() {
        return new Queue(RabbitMqConstantsInterface.ES_SYNC_QUEUE, true);
    }

    @Bean
    public Binding esSyncBinding() {
        return BindingBuilder.bind(esSyncQueue()).to(esSyncExchange()).with(RabbitMqConstantsInterface.ES_SYNC_ROUTING_KEY).noargs();
    }

    // Elasticsearch 删除交换机
    @Bean
    public Exchange esDeleteExchange() {
        return ExchangeBuilder.fanoutExchange(RabbitMqConstantsInterface.ES_DELETE_EXCHANGE_NAME).durable(true).build();
    }

    @Bean
    public Queue esDeleteQueue() {
        return new Queue(RabbitMqConstantsInterface.ES_DELETE_QUEUE, true);
    }

    @Bean
    public Binding esDeleteBinding() {
        return BindingBuilder.bind(esDeleteQueue()).to(esDeleteExchange()).with(RabbitMqConstantsInterface.ES_DELETE_ROUTING_KEY).noargs();
    }

}

