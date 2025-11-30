package com.justword.message.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户连接实体（用于管理 WebSocket 连接）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("user_connections")
public class UserConnection {
    
    /**
     * 主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 连接ID（WebSocket Session ID）
     */
    private String connectionId;
    
    /**
     * 在线状态（online/offline）
     */
    private String onlineStatus;
    
    /**
     * 最后活跃时间
     */
    private LocalDateTime lastActiveTime;
    
    /**
     * 创建时间
     */
    private LocalDateTime createTime;
}



