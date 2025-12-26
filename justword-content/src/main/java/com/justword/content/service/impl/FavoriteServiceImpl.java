package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.exception.BusinessException;
import com.justword.common.result.ResultCode;
import com.justword.content.entity.Content;
import com.justword.content.entity.UserContent;
import com.justword.content.mapper.ContentMapper;
import com.justword.content.mapper.FavoriteMapper;
import com.justword.content.service.ContentSearchService;
import com.justword.content.service.IFavoriteService;
import com.justword.content.entity.constants.RabbitMqConstantsInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import com.justword.feign.UserFeign;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl extends ServiceImpl<FavoriteMapper, UserContent> implements IFavoriteService {
    
    @Autowired
    private FavoriteMapper favoriteMapper;
    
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
    public void addFavorite(Long userId, Long contentId) {
        Content content = contentMapper.selectById(contentId);
        if (content == null) {
            throw new BusinessException(ResultCode.CONTENT_NOT_FOUND);
        }
        
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId)
                    .eq(UserContent::getContentId, contentId);
        UserContent existing = favoriteMapper.selectOne(queryWrapper);
        
        // 如果已经收藏过，则取消收藏（切换逻辑）
        if (existing != null) {
            removeFavorite(userId, contentId);
            return;
        }
        
        UserContent userContent = new UserContent();
        userContent.setUserId(userId);
        userContent.setContentId(contentId);
        userContent.setCreateTime(LocalDateTime.now());
        favoriteMapper.insert(userContent);
        
        // 异步更新Content的favoriteCount（只更新favorite_count字段，不更新其他字段）
        // 使用增量更新，避免更新所有字段
        contentMapper.incrementFavoriteCount(contentId, 1);
        
        // 通过 RabbitMQ 异步更新内容作者的统计数据（增量更新）
        sendStatisticsIncrementMessage(content.getUserId(), "FAVORITE_COUNT", 1);
        // 更新用户的"我的收藏"统计（增量更新）
        sendStatisticsIncrementMessage(userId, "MY_FAVORITE_COUNT", 1);
        
        // 记录每日统计（异步）
        if (contentDailyStatsService != null) {
            contentDailyStatsService.recordContentFavorite(contentId);
        }
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeFavorite(Long userId, Long contentId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId)
                    .eq(UserContent::getContentId, contentId);
        UserContent userContent = favoriteMapper.selectOne(queryWrapper);
        if (userContent == null) {
            // 如果记录不存在，静默返回（可能是重复调用或状态不一致）
            return;
        }
        
        // 获取内容信息，用于更新作者统计数据
        Content content = contentMapper.selectById(contentId);
        
        // 删除该用户对该内容的所有收藏记录，避免历史重复数据残留
        favoriteMapper.delete(queryWrapper);
        
        // 异步更新Content的favoriteCount（只更新favorite_count字段，不更新其他字段）
        // 使用增量更新，避免更新所有字段
        contentMapper.incrementFavoriteCount(contentId, -1);
        
        // 通过 RabbitMQ 异步更新内容作者的统计数据（增量更新）
        if (content != null) {
            sendStatisticsIncrementMessage(content.getUserId(), "FAVORITE_COUNT", -1);
            // 更新用户的"我的收藏"统计（增量更新）
            sendStatisticsIncrementMessage(userId, "MY_FAVORITE_COUNT", -1);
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
    public boolean isFavorited(Long userId, Long contentId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId)
                    .eq(UserContent::getContentId, contentId);
        return favoriteMapper.selectCount(queryWrapper) > 0;
    }
    
    @Override
    public IPage<UserContent> getUserFavorites(Long userId, int page, int size) {
        Page<UserContent> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId)
                    .orderByDesc(UserContent::getCreateTime);
        return favoriteMapper.selectPage(pageParam, queryWrapper);
    }
    
    @Override
    public Long getFavoriteCount(Long contentId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getContentId, contentId);
        return favoriteMapper.selectCount(queryWrapper);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByContentId(Long contentId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getContentId, contentId);
        favoriteMapper.delete(queryWrapper);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteByUserId(Long userId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId);
        favoriteMapper.delete(queryWrapper);
    }
    
    @Override
    public IPage<Content> getFavoriteContents(Long userId, int page, int size, String keyword) {
        // 构建收藏记录查询条件（按收藏时间倒序）
        LambdaQueryWrapper<UserContent> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(UserContent::getUserId, userId)
                       .orderByDesc(UserContent::getCreateTime);
        
        // 如果有搜索关键词，使用 ES 搜索
        if (StringUtils.hasText(keyword) && contentSearchService != null) {
            try {
                // 先获取用户收藏的所有内容ID（用于 ES 搜索范围限制）
                List<UserContent> allFavorites = favoriteMapper.selectList(favoriteWrapper);
                if (allFavorites.isEmpty()) {
                    return new Page<>(page, size, 0);
                }
                
                List<Long> favoriteContentIds = allFavorites.stream()
                        .map(UserContent::getContentId)
                        .collect(Collectors.toList());
                
                // 在收藏的内容ID范围内搜索
                ContentSearchService.SearchResult searchResult = contentSearchService.search(keyword, page, size, favoriteContentIds);
                
                Page<Content> resultPage = new Page<>(page, size, searchResult.getTotal());
                resultPage.setRecords(searchResult.getContents());
                
                // 批量更新浏览量（优化：使用批量更新而不是逐个发送消息）
                if (searchResult.getContents() != null && !searchResult.getContents().isEmpty()) {
                    List<Long> contentIds = searchResult.getContents().stream()
                            .map(Content::getId)
                            .collect(Collectors.toList());
                    
                    try {
                        contentMapper.batchIncrementViewCount(contentIds);
                    } catch (Exception e) {
                        log.warn("批量更新浏览量失败，降级为单个更新: {}", e.getMessage());
                        // 降级为单个更新
                        searchResult.getContents().forEach(content ->
                                rabbitTemplate.convertAndSend(
                                        RabbitMqConstantsInterface.VIEW_FAVORITE_EXCHANGE_NAME,
                                        RabbitMqConstantsInterface.VIEW_FAVORITE_ROUTING_KEY,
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
        // 先分页查询收藏记录（按收藏时间倒序）
        Page<UserContent> favoritePage = new Page<>(page, size);
        IPage<UserContent> favoriteResult = favoriteMapper.selectPage(favoritePage, favoriteWrapper);

        if (favoriteResult.getRecords().isEmpty()) {
            return new Page<>(page, size, 0);
        }
        
        // 获取分页后的内容ID列表（保持收藏时间的顺序）
        List<Long> contentIds = favoriteResult.getRecords().stream()
                .map(UserContent::getContentId)
                .collect(Collectors.toList());
        
        // 根据内容ID列表查询内容（注意：这里不再分页，因为ID列表已经是分页后的）
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.in(Content::getId, contentIds);
        
        // 查询所有内容
        List<Content> allContents = contentMapper.selectList(contentWrapper);
        
        // 按照 contentIds 的顺序排序（保持收藏时间的顺序）
        Map<Long, Content> contentMap = allContents.stream()
                .collect(Collectors.toMap(Content::getId, content -> content));
        
        List<Content> orderedContents = contentIds.stream()
                .map(contentMap::get)
                .filter(content -> content != null)
                .collect(Collectors.toList());
        
        // 构建分页结果
        Page<Content> contentResult = new Page<>(page, size, favoriteResult.getTotal());
        contentResult.setRecords(orderedContents);
        
        // 批量更新浏览量（优化：使用批量更新而不是逐个发送消息）
        if (contentResult.getRecords() != null && !contentResult.getRecords().isEmpty()) {
            List<Long> viewContentIds = contentResult.getRecords().stream()
                    .map(Content::getId)
                    .collect(Collectors.toList());
            
            try {
                contentMapper.batchIncrementViewCount(viewContentIds);
            } catch (Exception e) {
                log.warn("批量更新浏览量失败，降级为单个更新: {}", e.getMessage());
                // 降级为单个更新
                contentResult.getRecords().forEach(content ->
                        rabbitTemplate.convertAndSend(
                                RabbitMqConstantsInterface.VIEW_FAVORITE_EXCHANGE_NAME,
                                RabbitMqConstantsInterface.VIEW_FAVORITE_ROUTING_KEY,
                                content.getId()
                        )
                );
            }
        }
        
        return contentResult;
    }
    
    @Override
    public Map<Long, Boolean> batchCheckFavorited(Long userId, List<Long> contentIds) {
        if (userId == null || contentIds == null || contentIds.isEmpty()) {
            return contentIds.stream().collect(Collectors.toMap(id -> id, id -> false));
        }
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId)
                    .in(UserContent::getContentId, contentIds);
        List<UserContent> favoritedRecords = favoriteMapper.selectList(queryWrapper);
        // 可能存在重复的收藏记录（例如历史数据），此处我们只关心“是否收藏过”，
        // 因此先初始化为 false，再将出现过的 contentId 标记为 true，避免 Collectors.toMap 重复 key 异常。
        Map<Long, Boolean> result = new HashMap<>();
        for (Long id : contentIds) {
            result.put(id, false);
        }
        for (UserContent favorite : favoritedRecords) {
            Long contentId = favorite.getContentId();
            if (contentId != null) {
                result.put(contentId, true);
            }
        }
        return result;
    }

    @Override
    public Map<Long, Long> batchGetFavoriteCounts(List<Long> contentIds) {
        if (contentIds == null || contentIds.isEmpty()) {
            return contentIds.stream().collect(Collectors.toMap(id -> id, id -> 0L));
        }
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.in(UserContent::getContentId, contentIds);
        List<UserContent> favorites = favoriteMapper.selectList(queryWrapper);
        
        Map<Long, Long> result = new HashMap<>();
        for (Long contentId : contentIds) {
            result.put(contentId, 0L);
        }
        for (UserContent favorite : favorites) {
            Long contentId = favorite.getContentId();
            result.put(contentId, result.getOrDefault(contentId, 0L) + 1);
        }
        return result;
    }
    
    @Override
    public Long countUserFavorites(Long userId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId);
        return favoriteMapper.selectCount(queryWrapper).longValue();
    }
}

