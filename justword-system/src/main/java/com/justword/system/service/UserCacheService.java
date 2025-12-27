package com.justword.system.service;

import com.justword.common.dto.UserDTO;

import java.util.List;

public interface UserCacheService {

    /**
     * 从 MySQL 拉取用户并刷新 Redis 缓存
     */
    List<UserDTO> loadUsersToCache();
}










