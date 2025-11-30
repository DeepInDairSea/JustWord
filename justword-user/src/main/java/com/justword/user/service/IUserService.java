package com.justword.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.common.dto.UserDTO;
import com.justword.user.entity.User;
import com.justword.user.entity.vo.UserProfileVO;

public interface IUserService extends IService<User> {
    UserDTO getUserById(Long id);
    UserDTO getUserByUsername(String username);
    UserDTO updateUser(Long userId, UserDTO userDTO);

    UserProfileVO getUserProfile(Long userId);
    void followUser(Long targetUserId);
    void unfollowUser(Long targetUserId);
}
