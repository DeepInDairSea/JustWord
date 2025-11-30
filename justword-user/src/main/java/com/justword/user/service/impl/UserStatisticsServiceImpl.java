package com.justword.user.service.impl;

import com.justword.common.result.Result;
import com.justword.feign.ContentFeign;
import com.justword.user.entity.UserStatistics;
import com.justword.user.entity.vo.UserStatisticsVO;
import com.justword.user.mapper.UserFollowMapper;
import com.justword.user.mapper.UserStatisticsMapper;
import com.justword.user.service.IUserStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户统计数据服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserStatisticsServiceImpl implements IUserStatisticsService {
    
    private final UserStatisticsMapper statisticsMapper;
    private final UserFollowMapper followMapper;
    private final ContentFeign contentFeign;
    
    @Override
    public UserStatisticsVO getUserStatistics(Long userId) {
        // 先从缓存表查询
        UserStatistics statistics = statisticsMapper.selectByUserId(userId);
        
        if (statistics != null) {
            // 如果缓存存在，直接返回
            return convertToVO(statistics);
        }
        
        // 如果缓存不存在，重新计算并保存
        return refreshUserStatistics(userId);
    }
    
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserStatisticsVO refreshUserStatistics(Long userId) {
        // 计算各项统计数据
        UserStatistics statistics = calculateStatistics(userId);
        
        // 保存或更新到数据库
        statisticsMapper.upsertStatistics(statistics);
        
        return convertToVO(statistics);
    }
    
    /**
     * 计算用户统计数据
     */
    private UserStatistics calculateStatistics(Long userId) {
        UserStatistics statistics = new UserStatistics();
        statistics.setUserId(userId);
        
        try {
            // 1. 统计发布内容数
            Result<Long> contentCountResult = contentFeign.countByUserId(userId);
            if (contentCountResult != null && contentCountResult.getData() != null) {
                statistics.setContentCount(contentCountResult.getData().intValue());
            } else {
                statistics.setContentCount(0);
            }
        } catch (Exception e) {
            log.warn("获取用户内容数量失败，userId={}, error={}", userId, e.getMessage());
            statistics.setContentCount(0);
        }
        
        try {
            // 2. 统计获得点赞总数
            Result<Long> likeCountResult = contentFeign.sumLikeCountByUserId(userId);
            if (likeCountResult != null && likeCountResult.getData() != null) {
                statistics.setLikeCount(likeCountResult.getData().intValue());
            } else {
                statistics.setLikeCount(0);
            }
        } catch (Exception e) {
            log.warn("获取用户点赞总数失败，userId={}, error={}", userId, e.getMessage());
            statistics.setLikeCount(0);
        }
        
        try {
            // 3. 统计获得收藏总数
            Result<Long> favoriteCountResult = contentFeign.sumFavoriteCountByUserId(userId);
            if (favoriteCountResult != null && favoriteCountResult.getData() != null) {
                statistics.setFavoriteCount(favoriteCountResult.getData().intValue());
            } else {
                statistics.setFavoriteCount(0);
            }
        } catch (Exception e) {
            log.warn("获取用户收藏总数失败，userId={}, error={}", userId, e.getMessage());
            statistics.setFavoriteCount(0);
        }
        
        try {
            // 4. 统计总浏览量
            Result<Long> viewCountResult = contentFeign.sumViewCountByUserId(userId);
            if (viewCountResult != null && viewCountResult.getData() != null) {
                statistics.setViewCount(viewCountResult.getData());
            } else {
                statistics.setViewCount(0L);
            }
        } catch (Exception e) {
            log.warn("获取用户浏览量总数失败，userId={}, error={}", userId, e.getMessage());
            statistics.setViewCount(0L);
        }
        
        // 5. 统计粉丝数（从 user_follow 表查询）
        try {
            Integer followerCount = followMapper.countFollowers(userId);
            statistics.setFollowerCount(followerCount != null ? followerCount : 0);
        } catch (Exception e) {
            log.warn("获取粉丝数失败，userId={}, error={}", userId, e.getMessage());
            statistics.setFollowerCount(0);
        }
        
        // 6. 统计关注数（从 user_follow 表查询）
        try {
            Integer followingCount = followMapper.countFollowing(userId);
            statistics.setFollowingCount(followingCount != null ? followingCount : 0);
        } catch (Exception e) {
            log.warn("获取关注数失败，userId={}, error={}", userId, e.getMessage());
            statistics.setFollowingCount(0);
        }
        
        try {
            // 7. 统计评论总数
            Result<Long> commentCountResult = contentFeign.sumCommentCountByUserId(userId);
            if (commentCountResult != null && commentCountResult.getData() != null) {
                statistics.setCommentCount(commentCountResult.getData().intValue());
            } else {
                statistics.setCommentCount(0);
            }
        } catch (Exception e) {
            log.warn("获取用户评论总数失败，userId={}, error={}", userId, e.getMessage());
            statistics.setCommentCount(0);
        }
        
        return statistics;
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

