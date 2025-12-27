package com.justword.common.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户事件：用于 MQ 异步同步用户信息到 Redis 缓存
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEvent implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    /**
     * 事件类型
     */
    public enum EventType {
        USER_CREATED,   // 用户注册
        USER_UPDATED,   // 用户信息更新
        USER_DELETED    // 用户删除（预留）
    }
    
    /**
     * 事件类型
     */
    private EventType eventType;
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 用户名
     */
    private String username;
    
    /**
     * 昵称
     */
    private String nickname;
    
    /**
     * 头像
     */
    private String avatar;
    
    /**
     * 邮箱
     */
    private String email;
    
    /**
     * 简介
     */
    private String bio;
    
    /**
     * 事件发生时间
     */
    private LocalDateTime occurredAt;
}


















