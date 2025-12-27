package com.justword.content.listener;

import com.justword.content.entity.Content;
import com.justword.content.mapper.ContentMapper;
import com.justword.content.service.ContentSearchService;
import com.justword.content.service.IContentService;
import com.justword.content.entity.constants.RabbitMqConstantsInterface;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 内容消息监听器
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ContentListener {
    
    private final IContentService contentService;
    private final ContentSearchService contentSearchService;
    private final ContentMapper contentMapper;
    
    @RabbitListener(queues = RabbitMqConstantsInterface.VIEW_LIKE_COUNT_QUEUE)
    public void handleLikeViewCount(Long contentId) {
        processViewCount(contentId);
    }

    @RabbitListener(queues = RabbitMqConstantsInterface.VIEW_FAVORITE_COUNT_QUEUE)
    public void handleFavoriteViewCount(Long contentId) {
        processViewCount(contentId);
    }

    private void processViewCount(Long contentId) {
        try {
            contentService.incrementViewCount(contentId);
            log.debug("内容 {} 浏览量已更新", contentId);
        } catch (Exception e) {
            log.error("更新内容浏览量失败: contentId={}", contentId, e);
        }
    }

    /**
     * 监听 ES 同步队列，异步将内容同步到 ES
     */
    @RabbitListener(queues = RabbitMqConstantsInterface.ES_SYNC_QUEUE)
    public void handleEsSync(Long contentId) {
        try {
            Content content = contentMapper.selectById(contentId);
            if (content != null) {
                contentSearchService.saveContent(content);
                log.debug("内容 {} 已同步到 Elasticsearch", contentId);
            } else {
                log.warn("内容不存在，无法同步到 ES: contentId={}", contentId);
            }
        } catch (Exception e) {
            log.error("同步内容到 Elasticsearch 失败: contentId={}", contentId, e);
        }
    }

    /**
     * 监听 ES 删除队列，异步从 ES 删除内容
     */
    @RabbitListener(queues = RabbitMqConstantsInterface.ES_DELETE_QUEUE)
    public void handleEsDelete(Long contentId) {
        try {
            contentSearchService.deleteContent(contentId);
            log.debug("内容 {} 已从 Elasticsearch 删除", contentId);
        } catch (Exception e) {
            log.error("从 Elasticsearch 删除内容失败: contentId={}", contentId, e);
        }
    }
}




















