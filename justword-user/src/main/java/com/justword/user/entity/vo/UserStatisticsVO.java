package com.justword.user.entity.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户统计数据 VO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserStatisticsVO {
    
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
}

