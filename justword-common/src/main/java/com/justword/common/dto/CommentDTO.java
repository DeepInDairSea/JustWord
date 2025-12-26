package com.justword.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评论 DTO（包含用户信息）
 */
@Data
public class CommentDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long commentId;
    private Long userId;
    private String userName;
    private String nickname;
    private String avatar;
    private String content;
    private Long parentId;
    private Boolean isLiked;
    private Integer likeCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

