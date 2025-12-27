package com.justword.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.content.entity.UserDailyStats;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;

/**
 * 用户每日统计Mapper
 */
@Mapper
public interface UserDailyStatsMapper extends BaseMapper<UserDailyStats> {
    
    /**
     * 更新用户每日访问统计（如果不存在则插入，存在则更新）
     */
    @Insert("INSERT INTO user_daily_stats (user_id, stat_date, total_view_count, content_count, create_time, update_time) " +
            "VALUES (#{userId}, #{statDate}, #{viewCount}, 1, NOW(), NOW()) " +
            "ON DUPLICATE KEY UPDATE total_view_count = total_view_count + #{viewCount}, " +
            "content_count = content_count + 1, update_time = NOW()")
    void updateUserDailyStats(@Param("userId") Long userId, 
                              @Param("statDate") LocalDate statDate, 
                              @Param("viewCount") Integer viewCount);
}








