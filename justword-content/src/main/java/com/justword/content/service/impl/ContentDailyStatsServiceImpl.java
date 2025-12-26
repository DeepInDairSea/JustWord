package com.justword.content.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.justword.content.entity.Content;
import com.justword.content.entity.ContentDailyStats;
import com.justword.content.entity.UserDailyStats;
import com.justword.content.mapper.ContentDailyStatsMapper;
import com.justword.content.mapper.ContentMapper;
import com.justword.content.mapper.UserDailyStatsMapper;
import com.justword.content.service.IContentDailyStatsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 内容每日统计服务实现
 * 使用Redis缓存热点数据，异步持久化到数据库
 */
@Slf4j
@Service
public class ContentDailyStatsServiceImpl implements IContentDailyStatsService {
    
    private static final String REDIS_KEY_HOT_CONTENTS = "hot:contents:today";
    private static final String REDIS_KEY_HOT_AUTHORS = "hot:authors:today";
    private static final String REDIS_KEY_CONTENT_STATS = "stats:content:";
    private static final String REDIS_KEY_USER_STATS = "stats:user:";
    private static final int MAX_HOT_ITEMS = 100; // 热点限制100条
    
    @Autowired
    private ContentDailyStatsMapper contentDailyStatsMapper;
    
    @Autowired
    private UserDailyStatsMapper userDailyStatsMapper;
    
    @Autowired
    private ContentMapper contentMapper;
    
    @Autowired(required = false)
    private RedisTemplate<String, Object> redisTemplate;
    
    @Override
    @Async
    public void recordContentView(Long contentId) {
        try {
            LocalDate today = LocalDate.now();
            String todayStr = today.toString();
            
            // 1. 更新Redis缓存（使用Sorted Set存储，score为访问量）
            if (redisTemplate != null) {
                String contentKey = REDIS_KEY_CONTENT_STATS + contentId + ":" + todayStr;
                redisTemplate.opsForValue().increment(contentKey);
                
                // 更新热点排行（Sorted Set）
                redisTemplate.opsForZSet().incrementScore(REDIS_KEY_HOT_CONTENTS, String.valueOf(contentId), 1);
                
                // 限制热点数量为100条，删除多余的
                Long size = redisTemplate.opsForZSet().zCard(REDIS_KEY_HOT_CONTENTS);
                if (size != null && size > MAX_HOT_ITEMS) {
                    // 删除排名100之后的内容
                    redisTemplate.opsForZSet().removeRange(REDIS_KEY_HOT_CONTENTS, 0, size - MAX_HOT_ITEMS - 1);
                }
                
                // 获取内容信息，更新用户统计
                Content content = contentMapper.selectById(contentId);
                if (content != null && content.getUserId() != null) {
                    String userKey = REDIS_KEY_USER_STATS + content.getUserId() + ":" + todayStr;
                    redisTemplate.opsForValue().increment(userKey);
                    
                    // 更新热门作者排行
                    redisTemplate.opsForZSet().incrementScore(REDIS_KEY_HOT_AUTHORS, String.valueOf(content.getUserId()), 1);
                    
                    // 限制热门作者数量为100条
                    Long authorSize = redisTemplate.opsForZSet().zCard(REDIS_KEY_HOT_AUTHORS);
                    if (authorSize != null && authorSize > MAX_HOT_ITEMS) {
                        redisTemplate.opsForZSet().removeRange(REDIS_KEY_HOT_AUTHORS, 0, authorSize - MAX_HOT_ITEMS - 1);
                    }
                }
            }
            
            // 2. 异步持久化到数据库
            persistContentView(contentId, today);
        } catch (Exception e) {
            log.error("记录内容访问失败，contentId: {}", contentId, e);
        }
    }
    
    @Async
    @Transactional(rollbackFor = Exception.class)
    protected void persistContentView(Long contentId, LocalDate today) {
        try {
            // 增加内容当日访问量
            contentDailyStatsMapper.incrementViewCount(contentId, today);
            
            // 获取内容信息，更新用户统计
            Content content = contentMapper.selectById(contentId);
            if (content != null && content.getUserId() != null) {
                userDailyStatsMapper.updateUserDailyStats(content.getUserId(), today, 1);
            }
        } catch (Exception e) {
            log.error("持久化内容访问失败，contentId: {}, date: {}", contentId, today, e);
        }
    }
    
    @Override
    @Async
    public void recordContentLike(Long contentId) {
        try {
            LocalDate today = LocalDate.now();
            
            // 异步持久化到数据库
            persistContentLike(contentId, today);
        } catch (Exception e) {
            log.error("记录内容点赞失败，contentId: {}", contentId, e);
        }
    }
    
    @Async
    @Transactional(rollbackFor = Exception.class)
    protected void persistContentLike(Long contentId, LocalDate today) {
        try {
            contentDailyStatsMapper.incrementLikeCount(contentId, today);
        } catch (Exception e) {
            log.error("持久化内容点赞失败，contentId: {}, date: {}", contentId, today, e);
        }
    }
    
    @Override
    @Async
    public void recordContentFavorite(Long contentId) {
        try {
            LocalDate today = LocalDate.now();
            
            // 异步持久化到数据库
            persistContentFavorite(contentId, today);
        } catch (Exception e) {
            log.error("记录内容收藏失败，contentId: {}", contentId, e);
        }
    }
    
    @Async
    @Transactional(rollbackFor = Exception.class)
    private void persistContentFavorite(Long contentId, LocalDate today) {
        try {
            contentDailyStatsMapper.incrementFavoriteCount(contentId, today);
        } catch (Exception e) {
            log.error("持久化内容收藏失败，contentId: {}, date: {}", contentId, today, e);
        }
    }
    
    @Override
    public List<Map<String, Object>> getHotContentsToday(int limit) {
        // 1. 首先从Redis获取
        if (redisTemplate != null) {
            try {
                List<Map<String, Object>> redisResult = getHotContentsFromRedis(limit);
                if (redisResult != null && !redisResult.isEmpty()) {
                    // 异步同步到数据库（如果Redis有数据但数据库没有）
                    syncToDatabaseAsync();
                    return redisResult;
                }
            } catch (Exception e) {
                log.warn("从Redis获取热点内容失败，降级到数据库查询: {}", e.getMessage());
            }
        }
        
        // 2. Redis没有数据，从数据库获取
        return getHotContentsFromDatabase(limit);
    }
    
    private List<Map<String, Object>> getHotContentsFromRedis(int limit) {
        // 从Sorted Set获取排名前limit的内容（按score降序）
        Set<ZSetOperations.TypedTuple<Object>> tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(REDIS_KEY_HOT_CONTENTS, 0, limit - 1);
        
        if (tuples == null || tuples.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<Long> contentIds = new ArrayList<>();
        Map<Long, Double> scoreMap = new HashMap<>();
        
        for (ZSetOperations.TypedTuple<Object> tuple : tuples) {
            Long contentId = Long.parseLong(tuple.getValue().toString());
            contentIds.add(contentId);
            scoreMap.put(contentId, tuple.getScore());
        }
        
        // 获取内容详情
        List<Content> contents = contentMapper.selectBatchIds(contentIds);
        Map<Long, Content> contentMap = contents.stream()
                .collect(Collectors.toMap(Content::getId, c -> c));
        
        // 组装结果
        List<Map<String, Object>> result = new ArrayList<>();
        for (Long contentId : contentIds) {
            Content content = contentMap.get(contentId);
            if (content != null) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", content.getId());
                item.put("userId", content.getUserId());
                item.put("text", content.getText());
                item.put("likeCount", content.getLikeCount());
                item.put("viewCount", content.getViewCount());
                item.put("createTime", content.getCreateTime());
                item.put("todayViewCount", scoreMap.get(contentId).intValue());
                result.add(item);
            }
        }
        
        return result;
    }
    
    private List<Map<String, Object>> getHotContentsFromDatabase(int limit) {
        LocalDate today = LocalDate.now();
        
        LambdaQueryWrapper<ContentDailyStats> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ContentDailyStats::getStatDate, today)
                .eq(ContentDailyStats::getIsDeleted, 0) // 只查询未删除的
                .orderByDesc(ContentDailyStats::getViewCount)
                .last("LIMIT " + limit);
        
        List<ContentDailyStats> stats = contentDailyStatsMapper.selectList(wrapper);
        
        // 获取内容详情
        List<Long> contentIds = stats.stream()
                .map(ContentDailyStats::getContentId)
                .collect(Collectors.toList());
        
        if (contentIds.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<Content> contents = contentMapper.selectBatchIds(contentIds);
        Map<Long, Content> contentMap = contents.stream()
                .collect(Collectors.toMap(Content::getId, c -> c));
        
        // 组装结果
        List<Map<String, Object>> result = new ArrayList<>();
        for (ContentDailyStats stat : stats) {
            Content content = contentMap.get(stat.getContentId());
            if (content != null) {
                Map<String, Object> item = new HashMap<>();
                item.put("id", content.getId());
                item.put("userId", content.getUserId());
                item.put("text", content.getText());
                item.put("likeCount", content.getLikeCount());
                item.put("viewCount", stat.getViewCount());
                item.put("createTime", content.getCreateTime());
                item.put("todayViewCount", stat.getViewCount());
                result.add(item);
            }
        }
        
        // 同步到Redis（异步）
        syncContentStatsToRedis(stats);
        
        return result;
    }
    
    @Override
    public List<Map<String, Object>> getHotAuthorsToday(int limit) {
        // 1. 首先从Redis获取
        if (redisTemplate != null) {
            try {
                List<Map<String, Object>> redisResult = getHotAuthorsFromRedis(limit);
                if (redisResult != null && !redisResult.isEmpty()) {
                    // 异步同步到数据库
                    syncToDatabaseAsync();
                    return redisResult;
                }
            } catch (Exception e) {
                log.warn("从Redis获取热门作者失败，降级到数据库查询: {}", e.getMessage());
            }
        }
        
        // 2. Redis没有数据，从数据库获取
        return getHotAuthorsFromDatabase(limit);
    }
    
    private List<Map<String, Object>> getHotAuthorsFromRedis(int limit) {
        // 从Sorted Set获取排名前limit的作者（按score降序）
        Set<ZSetOperations.TypedTuple<Object>> tuples = redisTemplate.opsForZSet()
                .reverseRangeWithScores(REDIS_KEY_HOT_AUTHORS, 0, limit - 1);
        
        if (tuples == null || tuples.isEmpty()) {
            return new ArrayList<>();
        }
        
        List<Map<String, Object>> result = new ArrayList<>();
        for (ZSetOperations.TypedTuple<Object> tuple : tuples) {
            Map<String, Object> item = new HashMap<>();
            item.put("userId", Long.parseLong(tuple.getValue().toString()));
            item.put("totalViewCount", tuple.getScore().intValue());
            result.add(item);
        }
        
        return result;
    }
    
    private List<Map<String, Object>> getHotAuthorsFromDatabase(int limit) {
        LocalDate today = LocalDate.now();
        
        LambdaQueryWrapper<UserDailyStats> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(UserDailyStats::getStatDate, today)
                .eq(UserDailyStats::getIsDeleted, 0) // 只查询未删除的
                .orderByDesc(UserDailyStats::getTotalViewCount)
                .last("LIMIT " + limit);
        
        List<UserDailyStats> stats = userDailyStatsMapper.selectList(wrapper);
        
        // 组装结果
        List<Map<String, Object>> result = new ArrayList<>();
        for (UserDailyStats stat : stats) {
            Map<String, Object> item = new HashMap<>();
            item.put("userId", stat.getUserId());
            item.put("totalViewCount", stat.getTotalViewCount());
            item.put("contentCount", stat.getContentCount());
            result.add(item);
        }
        
        // 同步到Redis（异步）
        syncUserStatsToRedis(stats);
        
        return result;
    }
    
    /**
     * 异步同步Redis数据到数据库
     */
    @Async
    protected void syncToDatabaseAsync() {
        // 这个方法可以在定时任务中调用，定期将Redis数据同步到数据库
        // 这里只是占位，实际同步逻辑在recordContentView等方法中已经实现
    }
    
    /**
     * 异步同步内容统计数据到Redis
     */
    @Async
    protected void syncContentStatsToRedis(List<ContentDailyStats> stats) {
        if (redisTemplate == null || stats == null || stats.isEmpty()) {
            return;
        }
        
        try {
            for (ContentDailyStats stat : stats) {
                redisTemplate.opsForZSet().add(REDIS_KEY_HOT_CONTENTS, 
                        String.valueOf(stat.getContentId()), 
                        stat.getViewCount().doubleValue());
            }
            
            // 限制热点数量
            Long size = redisTemplate.opsForZSet().zCard(REDIS_KEY_HOT_CONTENTS);
            if (size != null && size > MAX_HOT_ITEMS) {
                redisTemplate.opsForZSet().removeRange(REDIS_KEY_HOT_CONTENTS, 0, size - MAX_HOT_ITEMS - 1);
            }
        } catch (Exception e) {
            log.error("同步数据到Redis失败", e);
        }
    }
    
    /**
     * 异步同步用户统计数据到Redis
     */
    @Async
    protected void syncUserStatsToRedis(List<UserDailyStats> stats) {
        if (redisTemplate == null || stats == null || stats.isEmpty()) {
            return;
        }
        
        try {
            for (UserDailyStats stat : stats) {
                redisTemplate.opsForZSet().add(REDIS_KEY_HOT_AUTHORS, 
                        String.valueOf(stat.getUserId()), 
                        stat.getTotalViewCount().doubleValue());
            }
            
            // 限制热点数量
            Long size = redisTemplate.opsForZSet().zCard(REDIS_KEY_HOT_AUTHORS);
            if (size != null && size > MAX_HOT_ITEMS) {
                redisTemplate.opsForZSet().removeRange(REDIS_KEY_HOT_AUTHORS, 0, size - MAX_HOT_ITEMS - 1);
            }
        } catch (Exception e) {
            log.error("同步用户统计数据到Redis失败", e);
        }
    }
    
    /**
     * 逻辑删除超出100条的热点数据（用于年度热点报告）
     */
    @Async
    @Transactional(rollbackFor = Exception.class)
    public void markExcessAsDeleted() {
        try {
            LocalDate today = LocalDate.now();
            
            // 获取排名100之后的内容统计，标记为逻辑删除
            LambdaQueryWrapper<ContentDailyStats> contentWrapper = new LambdaQueryWrapper<>();
            contentWrapper.eq(ContentDailyStats::getStatDate, today)
                    .eq(ContentDailyStats::getIsDeleted, 0)
                    .orderByDesc(ContentDailyStats::getViewCount)
                    .last("LIMIT 100, 999999"); // 跳过前100条
            
            List<ContentDailyStats> excessContents = contentDailyStatsMapper.selectList(contentWrapper);
            if (!excessContents.isEmpty()) {
                List<Long> ids = excessContents.stream().map(ContentDailyStats::getId).collect(Collectors.toList());
                LambdaUpdateWrapper<ContentDailyStats> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.in(ContentDailyStats::getId, ids)
                        .set(ContentDailyStats::getIsDeleted, 1);
                contentDailyStatsMapper.update(null, updateWrapper);
                log.info("逻辑删除了{}条超出限制的内容统计", ids.size());
            }
            
            // 获取排名100之后的用户统计，标记为逻辑删除
            LambdaQueryWrapper<UserDailyStats> userWrapper = new LambdaQueryWrapper<>();
            userWrapper.eq(UserDailyStats::getStatDate, today)
                    .eq(UserDailyStats::getIsDeleted, 0)
                    .orderByDesc(UserDailyStats::getTotalViewCount)
                    .last("LIMIT 100, 999999");
            
            List<UserDailyStats> excessUsers = userDailyStatsMapper.selectList(userWrapper);
            if (!excessUsers.isEmpty()) {
                List<Long> ids = excessUsers.stream().map(UserDailyStats::getId).collect(Collectors.toList());
                LambdaUpdateWrapper<UserDailyStats> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.in(UserDailyStats::getId, ids)
                        .set(UserDailyStats::getIsDeleted, 1);
                userDailyStatsMapper.update(null, updateWrapper);
                log.info("逻辑删除了{}条超出限制的用户统计", ids.size());
            }
        } catch (Exception e) {
            log.error("标记超出限制的数据为逻辑删除失败", e);
        }
    }
}
