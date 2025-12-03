package com.justword.user.service.impl;

import com.justword.user.mapper.UserStatisticsMapper;
import com.justword.user.service.IUserStatisticsIncrementalUpdateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户统计数据增量更新服务实现
 * 
 * 用于在用户操作（点赞、收藏、发布等）时，只更新相关字段，避免全量重新计算
 * 
 * 使用场景：
 * - 用户发布内容时：contentCount +1
 * - 用户内容被点赞时：likeCount +1
 * - 用户内容被收藏时：favoriteCount +1
 * - 用户收藏内容时：myFavoriteCount +1
 * - 用户点赞内容时：myLikeCount +1
 * - 用户被关注时：followerCount +1
 * - 用户关注他人时：followingCount +1
 * - 用户内容收到评论时：commentCount +1
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserStatisticsIncrementalUpdateServiceImpl implements IUserStatisticsIncrementalUpdateService {
    
    private final UserStatisticsMapper statisticsMapper;
    
    /**
     * 增量更新发布内容数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementContentCount(Long userId) {
        try {
            statisticsMapper.incrementContentCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新发布内容数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新获得点赞数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementLikeCount(Long userId) {
        try {
            statisticsMapper.incrementLikeCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新获得点赞数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新获得收藏数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementFavoriteCount(Long userId) {
        try {
            statisticsMapper.incrementFavoriteCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新获得收藏数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新总浏览量
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementViewCount(Long userId, Long increment) {
        try {
            statisticsMapper.incrementViewCount(userId, increment);
        } catch (Exception e) {
            log.error("增量更新总浏览量失败，userId={}, increment={}, error={}", userId, increment, e.getMessage());
        }
    }
    
    /**
     * 增量更新评论数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementCommentCount(Long userId) {
        try {
            statisticsMapper.incrementCommentCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新评论数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新我的收藏数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementMyFavoriteCount(Long userId) {
        try {
            statisticsMapper.incrementMyFavoriteCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新我的收藏数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新我的喜欢数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementMyLikeCount(Long userId) {
        try {
            statisticsMapper.incrementMyLikeCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新我的喜欢数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新粉丝数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementFollowerCount(Long userId) {
        try {
            statisticsMapper.incrementFollowerCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新粉丝数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 增量更新关注数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void incrementFollowingCount(Long userId) {
        try {
            statisticsMapper.incrementFollowingCount(userId, 1);
        } catch (Exception e) {
            log.error("增量更新关注数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少发布内容数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementContentCount(Long userId) {
        try {
            statisticsMapper.incrementContentCount(userId, -1);
        } catch (Exception e) {
            log.error("减少发布内容数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少获得点赞数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementLikeCount(Long userId) {
        try {
            statisticsMapper.incrementLikeCount(userId, -1);
        } catch (Exception e) {
            log.error("减少获得点赞数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少获得收藏数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementFavoriteCount(Long userId) {
        try {
            statisticsMapper.incrementFavoriteCount(userId, -1);
        } catch (Exception e) {
            log.error("减少获得收藏数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少评论数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementCommentCount(Long userId) {
        try {
            statisticsMapper.incrementCommentCount(userId, -1);
        } catch (Exception e) {
            log.error("减少评论数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少我的收藏数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementMyFavoriteCount(Long userId) {
        try {
            statisticsMapper.incrementMyFavoriteCount(userId, -1);
        } catch (Exception e) {
            log.error("减少我的收藏数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少我的喜欢数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementMyLikeCount(Long userId) {
        try {
            statisticsMapper.incrementMyLikeCount(userId, -1);
        } catch (Exception e) {
            log.error("减少我的喜欢数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少粉丝数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementFollowerCount(Long userId) {
        try {
            statisticsMapper.incrementFollowerCount(userId, -1);
        } catch (Exception e) {
            log.error("减少粉丝数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
    
    /**
     * 减少关注数
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void decrementFollowingCount(Long userId) {
        try {
            statisticsMapper.incrementFollowingCount(userId, -1);
        } catch (Exception e) {
            log.error("减少关注数失败，userId={}, error={}", userId, e.getMessage());
        }
    }
}





