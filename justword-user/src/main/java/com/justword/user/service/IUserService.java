package com.justword.user.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.common.dto.UserDTO;
import com.justword.user.entity.User;

import java.util.List;

/**
 * 用户服务接口
 */
public interface IUserService extends IService<User> {
    
    UserDTO getUserById(Long id);
    
    List<UserDTO> getUsersByIds(List<Long> ids);
    
    List<UserDTO> searchUsers(String keyword, Integer limit);
    
    /**
     * 加载全部用户到 Redis 缓存，并返回列表
     */
    List<UserDTO> loadAllUsersToCache();
    
    // 注意：用户相关内容（发布、收藏、点赞）应该直接由前端调用content-service
    // 保持服务解耦：user-service只负责用户信息管理，content-service负责内容相关业务
    
    // ... 其他接口
}
