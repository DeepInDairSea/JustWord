package com.justword.user.service.impl;

import com.justword.user.dto.StatisticsUpdateMessage;
import com.justword.user.entity.constants.StatisticsMqConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * 统计数据消息生产者
 * 用于异步发送统计更新消息
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatisticsMessageProducer {
    
    private final RabbitTemplate rabbitTemplate;
    
    /**
     * 发送增量更新消息
     */
    public void sendIncrementMessage(Long userId, StatisticsUpdateMessage.UpdateType updateType, Integer increment) {
        try {
            StatisticsUpdateMessage message = StatisticsUpdateMessage.builder()
                .userId(userId)
                .updateType(updateType)
                .increment(increment)
                .build();
            
            rabbitTemplate.convertAndSend(
                StatisticsMqConstants.STATISTICS_INCREMENT_EXCHANGE_NAME,
                StatisticsMqConstants.STATISTICS_INCREMENT_ROUTING_KEY,
                message
            );
            
            log.debug("发送统计增量更新消息，userId={}, type={}, increment={}", userId, updateType, increment);
        } catch (Exception e) {
            log.error("发送统计增量更新消息失败，userId={}, type={}, increment={}, error={}", 
                userId, updateType, increment, e.getMessage());
        }
    }
    
    /**
     * 发送全量刷新消息
     */
    public void sendRefreshMessage(Long userId) {
        try {
            rabbitTemplate.convertAndSend(
                StatisticsMqConstants.STATISTICS_UPDATE_EXCHANGE_NAME,
                StatisticsMqConstants.STATISTICS_UPDATE_ROUTING_KEY,
                userId
            );
            
            log.debug("发送统计全量刷新消息，userId={}", userId);
        } catch (Exception e) {
            log.error("发送统计全量刷新消息失败，userId={}, error={}", userId, e.getMessage());
        }
    }
}





