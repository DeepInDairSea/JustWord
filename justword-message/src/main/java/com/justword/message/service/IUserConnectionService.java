package com.justword.message.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.message.entity.UserConnection;

/**
 * 用户连接服务接口
 */
public interface IUserConnectionService extends IService<UserConnection> {
    
    /**
     * 用户上线，建立连接
     * @param userId 用户ID
     * @param connectionId 连接ID
     */
    void userOnline(Long userId, String connectionId);
    
    /**
     * 用户下线，断开连接
     * @param userId 用户ID
     */
    void userOffline(Long userId);
    
    /**
     * 更新用户最后活跃时间
     * @param userId 用户ID
     */
    void updateLastActiveTime(Long userId);
    
    /**
     * 检查用户是否在线
     * @param userId 用户ID
     * @return 是否在线
     */
    boolean isUserOnline(Long userId);
    
    /**
     * 根据用户ID获取连接ID
     * @param userId 用户ID
     * @return 连接ID
     */
    String getConnectionId(Long userId);
}



