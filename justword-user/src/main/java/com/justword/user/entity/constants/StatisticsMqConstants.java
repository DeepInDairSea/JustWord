package com.justword.user.entity.constants;

/**
 * 统计数据 RabbitMQ 常量
 */
public interface StatisticsMqConstants {
    // 统计更新队列
    String STATISTICS_UPDATE_QUEUE = "statistics_update_queue";
    String STATISTICS_UPDATE_EXCHANGE_NAME = "statistics_update_exchange";
    String STATISTICS_UPDATE_ROUTING_KEY = "statistics_update_routing_key";
    
    // 统计增量更新队列
    String STATISTICS_INCREMENT_QUEUE = "statistics_increment_queue";
    String STATISTICS_INCREMENT_EXCHANGE_NAME = "statistics_increment_exchange";
    String STATISTICS_INCREMENT_ROUTING_KEY = "statistics_increment_routing_key";
}





