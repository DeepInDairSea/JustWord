package com.justword.user.entity.vo;

import com.justword.common.dto.ContentDTO;
import com.justword.feign.entity.Content;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class ContentVO {
    private Long id;
    private String text;
    private Integer likeCount;
    private Integer viewCount;
    private LocalDateTime createTime;

    public static ContentVO from(Content entity) {
        return ContentVO.builder()
                .id(entity.getId())
                .text(entity.getText())
                .likeCount(entity.getLikeCount())
                .viewCount(entity.getViewCount())
                .createTime(entity.getCreateTime())
                .build();
    }

    public static ContentVO from(ContentDTO entity) {
        return ContentVO.builder()
                .id(entity.getId())
                .text(entity.getText())
                .likeCount(entity.getLikeCount())
                .viewCount(entity.getViewCount())
                .createTime(entity.getCreateTime())
                .build();
    }
}
