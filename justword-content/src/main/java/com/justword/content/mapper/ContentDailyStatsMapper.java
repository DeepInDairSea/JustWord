package com.justword.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.content.entity.ContentDailyStats;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDate;

/**
 * 内容每日统计Mapper
 */
@Mapper
public interface ContentDailyStatsMapper extends BaseMapper<ContentDailyStats> {
    
    /**
     * 增加访问量（如果不存在则插入，存在则更新）
     */
    @Insert("INSERT INTO content_daily_stats (content_id, stat_date, view_count, create_time, update_time) " +
            "VALUES (#{contentId}, #{statDate}, 1, NOW(), NOW()) " +
            "ON DUPLICATE KEY UPDATE view_count = view_count + 1, update_time = NOW()")
    void incrementViewCount(@Param("contentId") Long contentId, @Param("statDate") LocalDate statDate);
    
    /**
     * 增加点赞数
     */
    @Update("UPDATE content_daily_stats SET like_count = like_count + 1, update_time = NOW() " +
            "WHERE content_id = #{contentId} AND stat_date = #{statDate}")
    void incrementLikeCount(@Param("contentId") Long contentId, @Param("statDate") LocalDate statDate);
    
    /**
     * 增加收藏数
     */
    @Update("UPDATE content_daily_stats SET favorite_count = favorite_count + 1, update_time = NOW() " +
            "WHERE content_id = #{contentId} AND stat_date = #{statDate}")
    void incrementFavoriteCount(@Param("contentId") Long contentId, @Param("statDate") LocalDate statDate);
}








