package com.justword.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.message.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息 Mapper
 */
@Mapper
public interface MessageMapper extends BaseMapper<Message> {
    
    /**
     * 查询用户未接收的消息（最近N天内）
     * @param receiverId 接收者ID（0 代表大厅消息）
     * @param status 消息状态
     * @param startTime 开始时间（用于限制查询范围）
     * @return 消息列表
     */
    List<Message> selectUnreceivedMessages(
            @Param("receiverId") Long receiverId,
            @Param("status") String status,
            @Param("startTime") LocalDateTime startTime
    );
    
    /**
     * 查询两个用户之间的消息历史
     * @param userId1 用户1 ID
     * @param userId2 用户2 ID
     * @param limit 限制数量
     * @return 消息列表
     */
    List<Message> selectConversationMessages(
            @Param("userId1") Long userId1,
            @Param("userId2") Long userId2,
            @Param("limit") Integer limit
    );
    
    /**
     * 删除过期消息
     * @param expireTime 过期时间
     * @return 删除数量
     */
    int deleteExpiredMessages(@Param("expireTime") LocalDateTime expireTime);
}



