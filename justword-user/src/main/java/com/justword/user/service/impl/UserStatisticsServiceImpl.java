package com.justword.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.result.Result;
import com.justword.feign.ContentFeign;
import com.justword.user.entity.UserStatistics;
import com.justword.user.entity.vo.UserStatisticsVO;
import com.justword.user.mapper.UserFollowMapper;
import com.justword.user.mapper.UserStatisticsMapper;
import com.justword.user.service.IUserStatisticsService;
import com.justword.user.service.impl.UserStatisticsCacheService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

/**
 * 用户统计数据服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserStatisticsServiceImpl extends ServiceImpl<UserStatisticsMapper,UserStatistics> implements IUserStatisticsService {
    
    private final UserStatisticsMapper statisticsMapper;
    private final UserFollowMapper followMapper;
    private final ContentFeign contentFeign;
    private final UserStatisticsCacheService cacheService;
    
    @Override
    public UserStatisticsVO getUserStatistics(Long userId) {
        // 1. 先从 Redis 缓存查询
        UserStatisticsVO cached = cacheService.getFromCache(userId);
        if (cached != null) {
            log.debug("从 Redis 缓存获取统计数据，userId={}", userId);
            return cached;
        }
        
        // 2. 从数据库缓存表查询
        UserStatistics statistics = statisticsMapper.selectByUserId(userId);
        
        if (statistics != null) {
            // 如果数据库缓存存在，转换为 VO 并写入 Redis 缓存
            UserStatisticsVO vo = convertToVO(statistics);
            cacheService.setToCache(userId, vo);
            return vo;
        }
        
        // 3. 如果缓存不存在，重新计算并保存
        return refreshUserStatistics(userId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserStatisticsVO refreshUserStatistics(Long userId) {
        // 计算各项统计数据
        UserStatistics statistics = calculateStatistics(userId);
        
        // 保存或更新到数据库
        statisticsMapper.upsertStatistics(statistics);
        
        // 转换为 VO
        UserStatisticsVO vo = convertToVO(statistics);
        
        // 更新 Redis 缓存
        cacheService.setToCache(userId, vo);
        
        return vo;
    }


    /**
     * 清除缓存（用于增量更新后清除缓存）
     */
    public void clearCache(Long userId) {
        cacheService.deleteCache(userId);
    }
    
    /**
     * 计算用户统计数据（使用异步并行查询优化性能）
     */
    private UserStatistics calculateStatistics(Long userId) {
        UserStatistics statistics = new UserStatistics();
        statistics.setUserId(userId);
        
        // 使用 CompletableFuture 异步并行查询所有数据
        CompletableFuture<Integer> contentCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.countByUserId(userId);
                    return (result != null && result.getData() != null) ? result.getData().intValue() : 0;
                } catch (Exception e) {
                    log.warn("获取用户内容数量失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取用户内容数量超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Integer> likeCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.sumLikeCountByUserId(userId);
                    return (result != null && result.getData() != null) ? result.getData().intValue() : 0;
                } catch (Exception e) {
                    log.warn("获取用户点赞总数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取用户点赞总数超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Integer> favoriteCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.sumFavoriteCountByUserId(userId);
                    return (result != null && result.getData() != null) ? result.getData().intValue() : 0;
                } catch (Exception e) {
                    log.warn("获取用户收藏总数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取用户收藏总数超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Long> viewCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.sumViewCountByUserId(userId);
                    return (result != null && result.getData() != null) ? result.getData() : 0L;
                } catch (Exception e) {
                    log.warn("获取用户浏览量总数失败，userId={}, error={}", userId, e.getMessage());
                    return 0L;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取用户浏览量总数超时，userId={}", userId);
                return 0L;
            });
        
        CompletableFuture<Integer> commentCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.sumCommentCountByUserId(userId);
                    return (result != null && result.getData() != null) ? result.getData().intValue() : 0;
                } catch (Exception e) {
                    log.warn("获取用户评论总数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取用户评论总数超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Integer> myFavoriteCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.countUserFavorites(userId);
                    return (result != null && result.getData() != null) ? result.getData().intValue() : 0;
                } catch (Exception e) {
                    log.warn("获取我的收藏数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取我的收藏数超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Integer> myLikeCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Result<Long> result = contentFeign.countUserLikes(userId);
                    return (result != null && result.getData() != null) ? result.getData().intValue() : 0;
                } catch (Exception e) {
                    log.warn("获取我的喜欢数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取我的喜欢数超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Integer> followerCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Integer count = followMapper.countFollowers(userId);
                    return count != null ? count : 0;
                } catch (Exception e) {
                    log.warn("获取粉丝数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取粉丝数超时，userId={}", userId);
                return 0;
            });
        
        CompletableFuture<Integer> followingCountFuture = CompletableFuture
            .supplyAsync(() -> {
                try {
                    Integer count = followMapper.countFollowing(userId);
                    return count != null ? count : 0;
                } catch (Exception e) {
                    log.warn("获取关注数失败，userId={}, error={}", userId, e.getMessage());
                    return 0;
                }
            })
            .orTimeout(5, java.util.concurrent.TimeUnit.SECONDS)
            .exceptionally(e -> {
                log.warn("获取关注数超时，userId={}", userId);
                return 0;
            });
        
        // 等待所有异步任务完成并设置结果
        try {
            statistics.setContentCount(contentCountFuture.get());
            statistics.setLikeCount(likeCountFuture.get());
            statistics.setFavoriteCount(favoriteCountFuture.get());
            statistics.setViewCount(viewCountFuture.get());
            statistics.setCommentCount(commentCountFuture.get());
            statistics.setMyFavoriteCount(myFavoriteCountFuture.get());
            statistics.setMyLikeCount(myLikeCountFuture.get());
            statistics.setFollowerCount(followerCountFuture.get());
            statistics.setFollowingCount(followingCountFuture.get());
        } catch (InterruptedException | ExecutionException e) {
            log.error("获取统计数据时发生异常，userId={}, error={}", userId, e.getMessage());
            // 设置默认值
            statistics.setContentCount(0);
            statistics.setLikeCount(0);
            statistics.setFavoriteCount(0);
            statistics.setViewCount(0L);
            statistics.setCommentCount(0);
            statistics.setMyFavoriteCount(0);
            statistics.setMyLikeCount(0);
            statistics.setFollowerCount(0);
            statistics.setFollowingCount(0);
        }
        
        return statistics;
    }
    
    @Override
    public Map<Long, UserStatisticsVO> batchGetUserStatistics(List<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return java.util.Collections.emptyMap();
        }
        
        java.util.Map<Long, UserStatisticsVO> result = new java.util.HashMap<>();
        
        // 批量从 Redis 缓存查询
        java.util.List<Long> uncachedUserIds = new java.util.ArrayList<>();
        for (Long userId : userIds) {
            UserStatisticsVO cached = cacheService.getFromCache(userId);
            if (cached != null) {
                result.put(userId, cached);
            } else {
                uncachedUserIds.add(userId);
            }
        }
        
        // 批量从数据库查询未缓存的用户
        if (!uncachedUserIds.isEmpty()) {
            for (Long userId : uncachedUserIds) {
                UserStatistics statistics = statisticsMapper.selectByUserId(userId);
                if (statistics != null) {
                    UserStatisticsVO vo = convertToVO(statistics);
                    result.put(userId, vo);
                    // 写入缓存
                    cacheService.setToCache(userId, vo);
                } else {
                    // 如果数据库也没有，重新计算
                    UserStatisticsVO vo = refreshUserStatistics(userId);
                    result.put(userId, vo);
                }
            }
        }
        
        return result;
    }
    
    /**
     * 转换为 VO
     */
    private UserStatisticsVO convertToVO(UserStatistics statistics) {
        UserStatisticsVO vo = new UserStatisticsVO();
        BeanUtils.copyProperties(statistics, vo);
        return vo;
    }
}

