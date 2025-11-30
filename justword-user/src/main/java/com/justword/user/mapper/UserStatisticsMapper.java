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
         follower_count, following_count, comment_count, last_updated)
        VALUES 
        (#{userId}, #{contentCount}, #{likeCount}, #{favoriteCount}, #{viewCount},
         #{followerCount}, #{followingCount}, #{commentCount}, NOW())
        ON DUPLICATE KEY UPDATE
        content_count = #{contentCount},
        like_count = #{likeCount},
        favorite_count = #{favoriteCount},
        view_count = #{viewCount},
        follower_count = #{followerCount},
        following_count = #{followingCount},
        comment_count = #{commentCount},
        last_updated = NOW()
        """)
    void upsertStatistics(UserStatistics statistics);
}

