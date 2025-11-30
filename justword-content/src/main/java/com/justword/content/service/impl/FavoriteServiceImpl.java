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
        if (existing != null) {
            throw new BusinessException(ResultCode.FAIL, "已经收藏过了");
        }
        
        UserContent userContent = new UserContent();
        userContent.setUserId(userId);
        userContent.setContentId(contentId);
        userContent.setCreateTime(LocalDateTime.now());
        favoriteMapper.insert(userContent);
        
        // 通过 RabbitMQ 异步更新内容作者的统计数据（增量更新）
        sendStatisticsIncrementMessage(content.getUserId(), "FAVORITE_COUNT", 1);
        // 更新用户的"我的收藏"统计（增量更新）
        sendStatisticsIncrementMessage(userId, "MY_FAVORITE_COUNT", 1);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeFavorite(Long userId, Long contentId) {
        LambdaQueryWrapper<UserContent> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(UserContent::getUserId, userId)
                    .eq(UserContent::getContentId, contentId);
        UserContent userContent = favoriteMapper.selectOne(queryWrapper);
        if (userContent == null) {
            throw new BusinessException(ResultCode.FAIL, "未收藏该内容");
        }
        
        // 获取内容信息，用于更新作者统计数据
        Content content = contentMapper.selectById(contentId);
        
        favoriteMapper.deleteById(userContent.getId());
        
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
        // 先获取用户收藏的所有内容ID
        LambdaQueryWrapper<UserContent> favoriteWrapper = new LambdaQueryWrapper<>();
        favoriteWrapper.eq(UserContent::getUserId, userId)
                       .orderByDesc(UserContent::getCreateTime);
        List<UserContent> allFavorites = favoriteMapper.selectList(favoriteWrapper);
        
        if (allFavorites.isEmpty()) {
            return new Page<>(page, size, 0);
        }
        
        List<Long> favoriteContentIds = allFavorites.stream()
                .map(UserContent::getContentId)
                .collect(Collectors.toList());
        
        // 如果有搜索关键词，使用 ES 搜索，限定在收藏的内容ID范围内
        if (StringUtils.hasText(keyword) && contentSearchService != null) {
            try {
                // 在收藏的内容ID范围内搜索
                ContentSearchService.SearchResult searchResult = contentSearchService.search(keyword, page, size, favoriteContentIds);
                
                Page<Content> resultPage = new Page<>(page, size, searchResult.getTotal());
                resultPage.setRecords(searchResult.getContents());
                
                // 异步为本次返回的内容增加浏览量
                if (searchResult.getContents() != null && !searchResult.getContents().isEmpty()) {
                    searchResult.getContents().forEach(content ->
                            rabbitTemplate.convertAndSend(
                                    RabbitMqConstantsInterface.VIEW_FAVORITE_EXCHANGE_NAME,
                                    RabbitMqConstantsInterface.VIEW_FAVORITE_ROUTING_KEY,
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
        Page<UserContent> favoritePage = new Page<>(page, size);
        IPage<UserContent> favoriteResult = favoriteMapper.selectPage(favoritePage, favoriteWrapper);

        if (favoriteResult.getRecords().isEmpty()) {
            return new Page<>(page, size, 0);
        }
        
        Page<Content> contentPage = new Page<>(page, size, favoriteResult.getTotal());
        LambdaQueryWrapper<Content> contentWrapper = new LambdaQueryWrapper<>();
        contentWrapper.in(Content::getId, 
            favoriteResult.getRecords().stream()
                .map(UserContent::getContentId)
                .collect(Collectors.toList()))
            .orderByDesc(Content::getCreateTime);
        
        IPage<Content> contentResult = contentMapper.selectPage(contentPage, contentWrapper);
        contentResult.setTotal(favoriteResult.getTotal());
        
        // 异步为本次返回的内容增加浏览量
        if (contentResult.getRecords() != null && !contentResult.getRecords().isEmpty()) {
            contentResult.getRecords().forEach(content ->
                    rabbitTemplate.convertAndSend(
                            RabbitMqConstantsInterface.VIEW_FAVORITE_EXCHANGE_NAME,
                            RabbitMqConstantsInterface.VIEW_FAVORITE_ROUTING_KEY,
                            content.getId()
                    )
            );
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
        return favoritedRecords.stream()
                .collect(Collectors.toMap(UserContent::getContentId, favorite -> true));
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

