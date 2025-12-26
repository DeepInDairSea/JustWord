package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.github.pagehelper.PageHelper;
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
    
    @Autowired(required = false)
    private com.justword.content.service.IContentDailyStatsService contentDailyStatsService;
    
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
        
        // 如果已经点赞过，则取消点赞（切换逻辑）
        if (existing != null) {
            removeLike(userId, contentId);
            return;
        }
        
        UserLike userLike = new UserLike();
        userLike.setUserId(userId);
        userLike.setContentId(contentId);
        userLike.setCreateTime(LocalDateTime.now());
        userLikeMapper.insert(userLike);
        
        // 异步更新Content的likeCount（只更新likeCount字段，不更新其他字段）
        // 使用增量更新，避免更新所有字段
        contentMapper.incrementLikeCount(contentId, 1);
        
        // 通过 RabbitMQ 异步更新ES索引
        rabbitTemplate.convertAndSend(
                RabbitMqConstantsInterface.ES_SYNC_EXCHANGE_NAME,
                RabbitMqConstantsInterface.ES_SYNC_ROUTING_KEY,
                contentId
        );
        
        // 通过 RabbitMQ 异步更新内容作者的统计数据（增量更新）
        sendStatisticsIncrementMessage(content.getUserId(), "LIKE_COUNT", 1);
        // 更新用户的"我的喜欢"统计（增量更新）
        sendStatisticsIncrementMessage(userId, "MY_LIKE_COUNT", 1);
        
        // 记录每日统计（异步）
        if (contentDailyStatsService != null) {
            contentDailyStatsService.recordContentLike(contentId);
        }
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeLike(Long userId, Long contentId) {
        LambdaQueryWrapper<UserLike> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserLike::getUserId, userId)
                    .eq(UserLike::getContentId, contentId);
        UserLike userLike = userLikeMapper.selectOne(queryWrapper);
        if (userLike == null) {
            // 如果记录不存在，静默返回（可能是重复调用或状态不一致）
            return;
        }
        userLikeMapper.deleteById(userLike.getId());
        
        // 异步更新Content的likeCount（只更新likeCount字段，不更新其他字段）
        // 使用增量更新，避免更新所有字段
        contentMapper.incrementLikeCount(contentId, -1);
        
        // 获取内容信息，用于更新统计数据
        Content content = contentMapper.selectById(contentId);
        if (content != null) {
            // 通过 RabbitMQ 异步更新ES索引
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
    public Page<Content> getLikeContents(Long userId, int page, int size, String keyword) {
        // 构建点赞记录查询条件（按点赞时间倒序）
        LambdaQueryWrapper<UserLike> likeWrapper = new LambdaQueryWrapper<>();
        likeWrapper.eq(UserLike::getUserId, userId)
                   .orderByDesc(UserLike::getCreateTime);
        
        // 如果有搜索关键词，使用 ES 搜索
        if (StringUtils.hasText(keyword) && contentSearchService != null) {
            try {
                // 先获取用户点赞的所有内容ID（用于 ES 搜索范围限制）
                List<UserLike> allLikes = userLikeMapper.selectList(likeWrapper);
                if (allLikes.isEmpty()) {
                    return new Page<>(page, size, 0);
                }
                
                List<Long> likeContentIds = allLikes.stream()
                        .map(UserLike::getContentId)
                        .collect(Collectors.toList());
                
                // 在点赞的内容ID范围内搜索
                ContentSearchService.SearchResult searchResult = contentSearchService.search(keyword, page, size, likeContentIds);
                
                Page<Content> resultPage = new Page<>(page, size, searchResult.getTotal());
                resultPage.setRecords(searchResult.getContents());
                
                // 批量更新浏览量（优化：使用批量更新而不是逐个发送消息）
                if (searchResult.getContents() != null && !searchResult.getContents().isEmpty()) {
                    List<Long> contentIds = searchResult.getContents().stream()
                            .map(Content::getId)
                            .collect(Collectors.toList());
                    
                    try {
                        contentMapper.batchIncrementViewCount(contentIds);
                        // 记录每日统计（异步）
                        for (Long contentId : contentIds) {
                            contentDailyStatsService.recordContentLike(contentId);
                        }
                    } catch (Exception e) {
                        log.warn("批量更新浏览量失败，降级为单个更新: {}", e.getMessage());
                        // 降级为单个更新
                        searchResult.getContents().forEach(content ->
                                rabbitTemplate.convertAndSend(
                                        RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                                        RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                                        content.getId()
                                )
                        );
                    }
                }

                return resultPage;
            } catch (Exception e) {
                log.warn("Elasticsearch 搜索失败，降级为数据库查询，keyword=" + keyword + ", error=" + e.getMessage());
                // ES 搜索失败，降级为数据库查询
            }
        }
        
        // 没有关键词或 ES 搜索失败，使用数据库查询
        // 先分页查询点赞记录（按点赞时间倒序）
        Page<UserLike> likePage = new Page<>(page, size);
        Page<UserLike> likeResult = userLikeMapper.selectPage(likePage, likeWrapper);

        if (likeResult.getRecords().isEmpty()) {
            return new Page<>(page, size, 0);
        }
        
        // 获取分页后的内容ID列表（保持点赞时间的顺序）
        List<Long> contentIds = likeResult.getRecords().stream()
                .map(UserLike::getContentId)
                .collect(Collectors.toList());
        
        // 根据内容ID列表查询内容（注意：这里不再分页，因为ID列表已经是分页后的）
        // 使用 FIELD() 函数保持 ID 列表的顺序（对应点赞时间的顺序）
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.in(Content::getId, contentIds);
        
        // 查询所有内容
        List<Content> allContents = contentMapper.selectList(contentWrapper);
        
        // 按照 contentIds 的顺序排序（保持点赞时间的顺序）
        Map<Long, Content> contentMap = allContents.stream()
                .collect(Collectors.toMap(Content::getId, content -> content));
        
        List<Content> orderedContents = contentIds.stream()
                .map(contentMap::get)
                .filter(content -> content != null)
                .collect(Collectors.toList());
        
        // 构建分页结果
        Page<Content> contentResult = new Page<>(page, size, likeResult.getTotal());
        contentResult.setRecords(orderedContents);
        
        // 批量更新浏览量（优化：使用批量更新而不是逐个发送消息）
        if (contentResult.getRecords() != null && !contentResult.getRecords().isEmpty()) {
            List<Long> viewContentIds = contentResult.getRecords().stream()
                    .map(Content::getId)
                    .collect(Collectors.toList());
            
            // 使用批量更新方法，减少数据库操作
            try {
                contentMapper.batchIncrementViewCount(viewContentIds);
            } catch (Exception e) {
                log.warn("批量更新浏览量失败，降级为单个更新: {}", e.getMessage());
                // 降级为单个更新
                contentResult.getRecords().forEach(content ->
                        rabbitTemplate.convertAndSend(
                                RabbitMqConstantsInterface.VIEW_LIKE_EXCHANGE_NAME,
                                RabbitMqConstantsInterface.VIEW_LIKE_ROUTING_KEY,
                                content.getId()
                        )
                );
            }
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

