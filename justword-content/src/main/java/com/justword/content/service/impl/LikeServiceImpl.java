package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.content.entity.Content;
import com.justword.content.entity.UserLike;
import com.justword.content.mapper.ContentMapper;
import com.justword.content.mapper.UserLikeMapper;
import com.justword.content.service.ContentSearchService;
import com.justword.content.service.ILikeService;
import com.justword.content.entity.constants.RabbitMqConstantsInterface;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import com.justword.feign.UserFeign;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

@Slf4j
@Service
public class LikeServiceImpl extends ServiceImpl<UserLikeMapper, UserLike> implements ILikeService {
    
    @Autowired
    private UserLikeMapper userLikeMapper;
    
    @Autowired
    private ContentMapper contentMapper;

    @Autowired
    private RabbitTemplate rabbitTemplate;
    
    @Autowired(required = false)
    private ContentSearchService contentSearchService;
    
    @Autowired(required = false)
    private UserFeign userFeign;
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addLike(Long userId, Long contentId) {
        Content content = contentMapper.selectById(contentId);
        if (content == null) {
            throw new BusinessException(ResultCode.CONTENT_NOT_FOUND);
        }
        
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId)
                    .eq(UserLike::getContentId, contentId);
        UserLike existing = userLikeMapper.selectOne(queryWrapper);
        if (existing != null) {
            throw new BusinessException(ResultCode.FAIL, "已经点赞过了");
        }
        
        UserLike userLike = new UserLike();
        userLike.setUserId(userId);
        userLike.setContentId(contentId);
        userLike.setCreateTime(LocalDateTime.now());
        userLikeMapper.insert(userLike);
        
        content.setLikeCount((content.getLikeCount() == null ? 0 : content.getLikeCount()) + 1);
        contentMapper.updateById(content);
        
        rabbitTemplate.convertAndSend(
                RabbitMqConstantsInterface.ES_SYNC_EXCHANGE_NAME,
                RabbitMqConstantsInterface.ES_SYNC_ROUTING_KEY,
                contentId
        );
        
        // 通过 RabbitMQ 异步更新内容作者的统计数据（增量更新）
        sendStatisticsIncrementMessage(content.getUserId(), "LIKE_COUNT", 1);
        // 更新用户的"我的喜欢"统计（增量更新）
        sendStatisticsIncrementMessage(userId, "MY_LIKE_COUNT", 1);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeLike(Long userId, Long contentId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId)
                    .eq(UserLike::getContentId, contentId);
        UserLike userLike = userLikeMapper.selectOne(queryWrapper);
        if (userLike == null) {
            throw new BusinessException(ResultCode.FAIL, "未点赞该内容");
        }
        userLikeMapper.deleteById(userLike.getId());
        
        Content content = contentMapper.selectById(contentId);
        if (content != null) {
            int currentCount = content.getLikeCount() == null ? 0 : content.getLikeCount();
            content.setLikeCount(Math.max(0, currentCount - 1));
            contentMapper.updateById(content);
            
            rabbitTemplate.convertAndSend(
                    RabbitMqConstantsInterface.ES_SYNC_EXCHANGE_NAME,
                    RabbitMqConstantsInterface.ES_SYNC_ROUTING_KEY,
                    contentId
            );
            
            // 通过 RabbitMQ 异步更新内容作者的统计数据（增量更新）
            sendStatisticsIncrementMessage(content.getUserId(), "LIKE_COUNT", -1);
            // 更新用户的"我的喜欢"统计（增量更新）
            sendStatisticsIncrementMessage(userId, "MY_LIKE_COUNT", -1);
        }
    }
    
    /**
     * 发送统计增量更新消息到 RabbitMQ
     */
    private void sendStatisticsIncrementMessage(Long userId, String updateType, Integer increment) {
        if (userId == null) {
            return;
        }
        
        try {
            // 构造消息
            java.util.Map<String, Object> message = new java.util.HashMap<>();
            message.put("userId", userId);
            message.put("updateType", updateType);
            message.put("increment", increment);
            
            // 发送到 RabbitMQ
            rabbitTemplate.convertAndSend(
                "statistics_increment_exchange",
                "statistics_increment_routing_key",
                message
            );
            
            log.debug("发送统计增量更新消息，userId={}, type={}, increment={}", userId, updateType, increment);
        } catch (Exception e) {
            log.warn("发送统计增量更新消息失败，userId={}, type={}, increment={}, error={}", 
                userId, updateType, increment, e.getMessage());
        }
    }
    
    @Override
    public boolean isLiked(Long userId, Long contentId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId)
                    .eq(UserLike::getContentId, contentId);
        return userLikeMapper.selectCount(queryWrapper) > 0;
    }
    
    @Override
    public Long getLikeCount(Long contentId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getContentId, contentId);
        return userLikeMapper.selectCount(queryWrapper);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByContentId(Long contentId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getContentId, contentId);
        userLikeMapper.delete(queryWrapper);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByUserId(Long userId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId);
        userLikeMapper.delete(queryWrapper);
    }
    
    @Override
    public IPage<Content> getLikeContents(Long userId, int page, int size, String keyword) {
        // 先获取用户点赞的所有内容ID
        LambdaQueryWrapper<UserLike> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(UserLike::getUserId, userId)
                   .orderByDesc(UserLike::getCreateTime);
        List<UserLike> allLikes = userLikeMapper.selectList(likeWrapper);
        
        if (allLikes.isEmpty()) {
            return new Page<>(page, size, 0);
        }
        
        List<Long> likeContentIds = allLikes.stream()
                .map(UserLike::getContentId)
                .collect(Collectors.toList());
        
        // 如果有搜索关键词，使用 ES 搜索，限定在点赞的内容ID范围内
        if (StringUtils.hasText(keyword) && contentSearchService != null) {
            try {
                // 在点赞的内容ID范围内搜索
                ContentSearchService.SearchResult searchResult = contentSearchService.search(keyword, page, size, likeContentIds);
                
                Page<Content> resultPage = new Page<>(page, size, searchResult.getTotal());
                resultPage.setRecords(searchResult.getContents());
                
                // 异步为本次返回的内容增加浏览量
                if (searchResult.getContents() != null && !searchResult.getContents().isEmpty()) {
                    searchResult.getContents().forEach(content ->
                            rabbitTemplate.convertAndSend(
                                    RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                                    RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                                    content.getId()
                            )
                    );
                }
                
                return resultPage;
            } catch (Exception e) {
                log.warn("Elasticsearch 搜索失败，降级为数据库查询，keyword=" + keyword + ", error=" + e.getMessage());
                // ES 搜索失败，降级为数据库查询
            }
        }
        
        // 没有关键词或 ES 搜索失败，使用数据库查询
        Page<UserLike> likePage = new Page<>(page, size);
        IPage<UserLike> likeResult = userLikeMapper.selectPage(likePage, likeWrapper);

        if (likeResult.getRecords().isEmpty()) {
            return new Page<>(page, size, 0);
        }
        
        Page<Content> contentPage = new Page<>(page, size, likeResult.getTotal());
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.in(Content::getId, 
            likeResult.getRecords().stream()
                .map(UserLike::getContentId)
                .collect(Collectors.toList()))
            .orderByDesc(Content::getCreateTime);
        
        IPage<Content> contentResult = contentMapper.selectPage(contentPage, contentWrapper);
        contentResult.setTotal(likeResult.getTotal());
        
        if (contentResult.getRecords() != null && !contentResult.getRecords().isEmpty()) {
            contentResult.getRecords().forEach(content ->
                    rabbitTemplate.convertAndSend(
                            RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                            RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                            content.getId()
                    )
            );
        }
        
        return contentResult;
    }
    
    @Override
    public Map<Long, Boolean> batchCheckLiked(Long userId, List<Long> contentIds) {
        if (userId == null || contentIds == null || contentIds.isEmpty()) {
            return contentIds.stream().collect(Collectors.toMap(id -> id, id -> false));
        }
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId)
                    .in(UserLike::getContentId, contentIds);
        List<UserLike> likes = userLikeMapper.selectList(queryWrapper);
        return likes.stream()
                .collect(Collectors.toMap(UserLike::getContentId, like -> true));
    }

    @Override
    public Map<Long, Long> batchGetLikeCounts(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return contentIds.stream().collect(Collectors.toMap(id -> id, id -> 0L));
        }
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(UserLike::getContentId, contentIds);
        List<UserLike> likes = userLikeMapper.selectList(queryWrapper);
        
        Map<Long, Long> result = new HashMap<>();
        for (Long contentId : contentIds) {
            result.put(contentId, 0L);
        }
        for (UserLike like : likes) {
            Long contentId = like.getContentId();
            result.put(contentId, result.getOrDefault(contentId, 0L) + 1);
        }
        return result;
    }
    
    @Override
    public Long countUserLikes(Long userId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId);
        return userLikeMapper.selectCount(queryWrapper).longValue();
    }
}

