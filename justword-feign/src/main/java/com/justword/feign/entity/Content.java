package com.justword.feign.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 内容实体
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Content {

    private Long id;
    
    private Long userId;
    
    private String text;
    
    private Integer likeCount;
    
    private Integer viewCount;
    
    private LocalDateTime createTime;
    
    private LocalDateTime updateTime;
}

