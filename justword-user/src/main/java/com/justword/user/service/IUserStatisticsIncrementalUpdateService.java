package com.justword.user.service;

/**
 * 用户统计数据增量更新服务接口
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
public interface IUserStatisticsIncrementalUpdateService {
    
    /**
     * 增量更新发布内容数
     */
    void incrementContentCount(Long userId);
    
    /**
     * 增量更新获得点赞数
     */
    void incrementLikeCount(Long userId);
    
    /**
     * 增量更新获得收藏数
     */
    void incrementFavoriteCount(Long userId);
    
    /**
     * 增量更新总浏览量
     */
    void incrementViewCount(Long userId, Long increment);
    
    /**
     * 增量更新评论数
     */
    void incrementCommentCount(Long userId);
    
    /**
     * 增量更新我的收藏数
     */
    void incrementMyFavoriteCount(Long userId);
    
    /**
     * 增量更新我的喜欢数
     */
    void incrementMyLikeCount(Long userId);
    
    /**
     * 增量更新粉丝数
     */
    void incrementFollowerCount(Long userId);
    
    /**
     * 增量更新关注数
     */
    void incrementFollowingCount(Long userId);
    
    /**
     * 减少发布内容数
     */
    void decrementContentCount(Long userId);
    
    /**
     * 减少获得点赞数
     */
    void decrementLikeCount(Long userId);
    
    /**
     * 减少获得收藏数
     */
    void decrementFavoriteCount(Long userId);
    
    /**
     * 减少评论数
     */
    void decrementCommentCount(Long userId);
    
    /**
     * 减少我的收藏数
     */
    void decrementMyFavoriteCount(Long userId);
    
    /**
     * 减少我的喜欢数
     */
    void decrementMyLikeCount(Long userId);
    
    /**
     * 减少粉丝数
     */
    void decrementFollowerCount(Long userId);
    
    /**
     * 减少关注数
     */
    void decrementFollowingCount(Long userId);
}





