package com.justword.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户统计数据实体
 */
@Data
@TableName("user_statistics")
public class UserStatistics {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    
    private Integer contentCount;
    
    private Integer likeCount;
    
    private Integer favoriteCount;
    
    private Long viewCount;
    
    private Integer followerCount;
    
    private Integer followingCount;
    
    private Integer commentCount;
    
    private Integer myFavoriteCount;
    
    private Integer myLikeCount;
    
    private LocalDateTime lastUpdated;
}

