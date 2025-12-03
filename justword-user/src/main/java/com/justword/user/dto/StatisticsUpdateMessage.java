package com.justword.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统计数据更新消息
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsUpdateMessage {
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 更新类型
     */
    private UpdateType updateType;
    
    /**
     * 增量值（正数表示增加，负数表示减少）
     */
    private Integer increment;
    
    /**
     * 更新类型枚举
     */
    public enum UpdateType {
        CONTENT_COUNT,           // 发布内容数
        LIKE_COUNT,              // 获得点赞数
        FAVORITE_COUNT,          // 获得收藏数
        VIEW_COUNT,              // 总浏览量
        COMMENT_COUNT,           // 评论数
        MY_FAVORITE_COUNT,       // 我的收藏数
        MY_LIKE_COUNT,           // 我的喜欢数
        FOLLOWER_COUNT,          // 粉丝数
        FOLLOWING_COUNT          // 关注数
    }
}





