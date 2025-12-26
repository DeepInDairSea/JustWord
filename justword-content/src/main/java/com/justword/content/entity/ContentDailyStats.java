package com.justword.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 内容每日访问统计实体
 */
@Data
@TableName("content_daily_stats")
public class ContentDailyStats {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long contentId;
    
    private LocalDate statDate;
    
    private Integer viewCount;
    
    private Integer likeCount;
    
    private Integer favoriteCount;
    
    private Integer isDeleted;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}

