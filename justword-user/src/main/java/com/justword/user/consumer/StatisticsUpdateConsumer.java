package com.justword.user.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.justword.user.dto.StatisticsUpdateMessage;
import com.justword.user.entity.constants.StatisticsMqConstants;
import com.justword.user.service.IUserStatisticsService;
import com.justword.user.service.IUserStatisticsIncrementalUpdateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 统计数据更新消费者
 * 异步处理统计更新消息
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StatisticsUpdateConsumer {
    
    private final IUserStatisticsIncrementalUpdateService incrementalUpdateService;
    private final IUserStatisticsService userStatisticsService;
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * 处理增量更新消息（支持 Map 格式，兼容内容服务发送的消息）
     */
    @RabbitListener(queues = StatisticsMqConstants.STATISTICS_INCREMENT_QUEUE)
    public void handleIncrementMessage(Object messageObj) {
        StatisticsUpdateMessage message;
        
        // 兼容 Map 格式的消息（从内容服务发送）
        if (messageObj instanceof Map) {
            Map<String, Object> map = (Map<String, Object>) messageObj;
            message = StatisticsUpdateMessage.builder()
                .userId(Long.valueOf(map.get("userId").toString()))
                .updateType(StatisticsUpdateMessage.UpdateType.valueOf(map.get("updateType").toString()))
                .increment(Integer.valueOf(map.get("increment").toString()))
                .build();
        } else if (messageObj instanceof StatisticsUpdateMessage) {
            message = (StatisticsUpdateMessage) messageObj;
        } else {
            log.warn("收到未知格式的统计更新消息，messageObj={}", messageObj);
            return;
        }
        
        handleIncrementMessageInternal(message);
    }
    
    /**
     * 处理增量更新消息（内部方法）
     */
    private void handleIncrementMessageInternal(StatisticsUpdateMessage message) {
        try {
            Long userId = message.getUserId();
            StatisticsUpdateMessage.UpdateType updateType = message.getUpdateType();
            Integer increment = message.getIncrement();
            
            switch (updateType) {
                case CONTENT_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementContentCount(userId);
                    } else {
                        incrementalUpdateService.decrementContentCount(userId);
                    }
                    break;
                case LIKE_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementLikeCount(userId);
                    } else {
                        incrementalUpdateService.decrementLikeCount(userId);
                    }
                    break;
                case FAVORITE_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementFavoriteCount(userId);
                    } else {
                        incrementalUpdateService.decrementFavoriteCount(userId);
                    }
                    break;
                case VIEW_COUNT:
                    incrementalUpdateService.incrementViewCount(userId, increment.longValue());
                    break;
                case COMMENT_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementCommentCount(userId);
                    } else {
                        incrementalUpdateService.decrementCommentCount(userId);
                    }
                    break;
                case MY_FAVORITE_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementMyFavoriteCount(userId);
                    } else {
                        incrementalUpdateService.decrementMyFavoriteCount(userId);
                    }
                    break;
                case MY_LIKE_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementMyLikeCount(userId);
                    } else {
                        incrementalUpdateService.decrementMyLikeCount(userId);
                    }
                    break;
                case FOLLOWER_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementFollowerCount(userId);
                    } else {
                        incrementalUpdateService.decrementFollowerCount(userId);
                    }
                    break;
                case FOLLOWING_COUNT:
                    if (increment > 0) {
                        incrementalUpdateService.incrementFollowingCount(userId);
                    } else {
                        incrementalUpdateService.decrementFollowingCount(userId);
                    }
                    break;
            }
            
            // 清除缓存
            if (userStatisticsService instanceof com.justword.user.service.impl.UserStatisticsServiceImpl) {
                ((com.justword.user.service.impl.UserStatisticsServiceImpl) userStatisticsService).clearCache(userId);
            }
            
            log.debug("处理统计增量更新消息成功，userId={}, type={}, increment={}", userId, updateType, increment);
        } catch (Exception e) {
            log.error("处理统计增量更新消息失败，message={}, error={}", message, e.getMessage(), e);
        }
    }
    
    /**
     * 处理全量刷新消息
     */
    @RabbitListener(queues = StatisticsMqConstants.STATISTICS_UPDATE_QUEUE)
    public void handleRefreshMessage(Long userId) {
        try {
            userStatisticsService.refreshUserStatistics(userId);
            log.debug("处理统计全量刷新消息成功，userId={}", userId);
        } catch (Exception e) {
            log.error("处理统计全量刷新消息失败，userId={}, error={}", userId, e.getMessage(), e);
        }
    }
}

