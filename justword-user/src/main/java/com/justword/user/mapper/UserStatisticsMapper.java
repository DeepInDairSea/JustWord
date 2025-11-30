package com.justword.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.user.entity.UserStatistics;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

/**
 * 用户统计数据 Mapper
 */
@Mapper
public interface UserStatisticsMapper extends BaseMapper<UserStatistics> {
    
    /**
     * 根据用户ID获取统计数据
     */
    @Select("SELECT * FROM user_statistics WHERE user_id = #{userId}")
    UserStatistics selectByUserId(@Param("userId") Long userId);
    
    /**
     * 更新或插入统计数据（如果不存在则插入，存在则更新）
     */
    @Update("""
        INSERT INTO user_statistics 
        (user_id, content_count, like_count, favorite_count, view_count, 
         follower_count, following_count, comment_count, my_favorite_count, my_like_count, last_updated)
        VALUES 
        (#{userId}, #{contentCount}, #{likeCount}, #{favoriteCount}, #{viewCount},
         #{followerCount}, #{followingCount}, #{commentCount}, #{myFavoriteCount}, #{myLikeCount}, NOW())
        ON DUPLICATE KEY UPDATE
        content_count = #{contentCount},
        like_count = #{likeCount},
        favorite_count = #{favoriteCount},
        view_count = #{viewCount},
        follower_count = #{followerCount},
        following_count = #{followingCount},
        comment_count = #{commentCount},
        my_favorite_count = #{myFavoriteCount},
        my_like_count = #{myLikeCount},
        last_updated = NOW()
        """)
    void upsertStatistics(UserStatistics statistics);
    
    /**
     * 增量更新发布内容数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, content_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        content_count = content_count + #{increment},
        last_updated = NOW()
        """)
    void incrementContentCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新获得点赞数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, like_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        like_count = like_count + #{increment},
        last_updated = NOW()
        """)
    void incrementLikeCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新获得收藏数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, favorite_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        favorite_count = favorite_count + #{increment},
        last_updated = NOW()
        """)
    void incrementFavoriteCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新总浏览量
     */
    @Update("""
        INSERT INTO user_statistics (user_id, view_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        view_count = view_count + #{increment},
        last_updated = NOW()
        """)
    void incrementViewCount(@Param("userId") Long userId, @Param("increment") Long increment);
    
    /**
     * 增量更新评论数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, comment_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        comment_count = comment_count + #{increment},
        last_updated = NOW()
        """)
    void incrementCommentCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新我的收藏数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, my_favorite_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        my_favorite_count = my_favorite_count + #{increment},
        last_updated = NOW()
        """)
    void incrementMyFavoriteCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新我的喜欢数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, my_like_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        my_like_count = my_like_count + #{increment},
        last_updated = NOW()
        """)
    void incrementMyLikeCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新粉丝数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, follower_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        follower_count = follower_count + #{increment},
        last_updated = NOW()
        """)
    void incrementFollowerCount(@Param("userId") Long userId, @Param("increment") Integer increment);
    
    /**
     * 增量更新关注数
     */
    @Update("""
        INSERT INTO user_statistics (user_id, following_count, last_updated)
        VALUES (#{userId}, #{increment}, NOW())
        ON DUPLICATE KEY UPDATE
        following_count = following_count + #{increment},
        last_updated = NOW()
        """)
    void incrementFollowingCount(@Param("userId") Long userId, @Param("increment") Integer increment);
}

