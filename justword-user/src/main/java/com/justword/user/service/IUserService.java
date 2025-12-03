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

    /**
     * 批量获取用户档案信息（含是否已关注）
     */
    java.util.List<UserProfileVO> batchGetUserProfiles(java.util.List<Long> userIds, Long currentUserId);
    
    /**
     * 批量获取用户基本信息（UserDTO）
     */
    java.util.List<UserDTO> batchGetUsers(java.util.List<Long> userIds);
}
