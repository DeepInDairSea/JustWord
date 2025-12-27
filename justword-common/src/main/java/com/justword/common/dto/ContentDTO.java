package com.justword.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 内容 DTO
 */
@Data
public class ContentDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private Long userId;
    private String username;
    private String nickname;
    private String avatar;
    private String text;
    private Integer likeCount;
    private Integer viewCount;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;


}




















