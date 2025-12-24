package com.justword.message.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.message.entity.Conversation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 会话列表 Mapper
 */
@Mapper
public interface ConversationMapper extends BaseMapper<Conversation> {
    
    /**
     * 更新会话的最后一条消息（允许 messageId 为 null）
     */
    @Update("<script>" +
            "UPDATE conversation_list SET " +
            "last_message_content = #{content}, " +
            "last_message_time = #{messageTime}, " +
            "update_time = NOW() " +
            "<if test='messageId != null'>" +
            ", last_message_id = #{messageId} " +
            "</if>" +
            "WHERE user_id = #{userId} AND other_user_id = #{otherUserId} AND is_deleted = 0" +
            "</script>")
    int updateLastMessage(@Param("userId") Long userId,
                         @Param("otherUserId") Long otherUserId,
                         @Param("messageId") Long messageId,
                         @Param("content") String content,
                         @Param("messageTime") java.time.LocalDateTime messageTime);
    
    /**
     * 增加未读消息数
     */
    @Update("UPDATE conversation_list SET " +
            "unread_count = unread_count + #{increment}, " +
            "update_time = NOW() " +
            "WHERE user_id = #{userId} AND other_user_id = #{otherUserId} AND is_deleted = 0")
    int incrementUnreadCount(@Param("userId") Long userId,
                            @Param("otherUserId") Long otherUserId,
                            @Param("increment") Integer increment);
    
    /**
     * 清零未读消息数
     */
    @Update("UPDATE conversation_list SET " +
            "unread_count = 0, " +
            "update_time = NOW() " +
            "WHERE user_id = #{userId} AND other_user_id = #{otherUserId} AND is_deleted = 0")
    int clearUnreadCount(@Param("userId") Long userId,
                        @Param("otherUserId") Long otherUserId);
    
    /**
     * 获取用户的会话列表（按最后消息时间倒序）
     */
    List<Conversation> selectConversationList(@Param("userId") Long userId,
                                              @Param("limit") Integer limit);
}

