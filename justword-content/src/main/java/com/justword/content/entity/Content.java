package com.justword.content.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 内容实体
 */
@Data
@TableName("content")
public class Content {
    
    @TableId(type = IdType.AUTO)
    private Long id;
    
    private Long userId;
    
    private String text;
    
    private Integer likeCount;
    
    private Integer viewCount;
    
    private Integer commentCount;
    
    private Integer favoriteCount;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}
















