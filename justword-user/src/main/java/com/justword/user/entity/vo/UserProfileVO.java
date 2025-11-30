package com.justword.user.entity.vo;

import com.justword.user.entity.User;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
@Data
@Builder
public class UserProfileVO {
    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String email;
    private String bio;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Boolean isFollowing;

    public static UserProfileVO from(User entity, boolean isFollowing) {
        return UserProfileVO.builder()
                .id(entity.getId())
                .username(entity.getUsername())
                .nickname(entity.getNickname())
                .avatar(entity.getAvatar())
                .email(entity.getEmail())
                .bio(entity.getBio())
                .createTime(entity.getCreateTime())
                .updateTime(entity.getUpdateTime())
                .isFollowing(isFollowing)
                .build();
    }
}
