package com.justword.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.message.entity.UserConnection;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户连接 Mapper
 */
@Mapper
public interface UserConnectionMapper extends BaseMapper<UserConnection> {
    
    /**
     * 根据用户ID查询连接信息
     * @param userId 用户ID
     * @return 连接信息
     */
    UserConnection selectByUserId(@Param("userId") Long userId);
    
    /**
     * 根据连接ID查询连接信息
     * @param connectionId 连接ID
     * @return 连接信息
     */
    UserConnection selectByConnectionId(@Param("connectionId") String connectionId);
    
    /**
     * 更新用户在线状态
     * @param userId 用户ID
     * @param status 状态
     * @return 更新数量
     */
    int updateOnlineStatus(@Param("userId") Long userId, @Param("status") String status);
}



