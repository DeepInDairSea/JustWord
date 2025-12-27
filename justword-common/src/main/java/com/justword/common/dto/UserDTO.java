package com.justword.common.dto;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户 DTO
 */
@Data
public class UserDTO implements Serializable {
    
    private static final long serialVersionUID = 1L;
    
    private Long id;
    private String username;
    private String nickname;
    private String password;
    private String avatar;
    private String email;
    private String bio;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}




















