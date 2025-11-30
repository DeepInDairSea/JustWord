package com.justword.user.mapper;

import org.apache.ibatis.annotations.*;

@Mapper
public interface UserFollowMapper {

    /**
     * 检查是否存在关注关系
     */
    @Select("""
                SELECT COUNT(1)
                FROM user_follow
                WHERE follower_id = #{followerId}
                  AND followee_id = #{followeeId}
                LIMIT 1
            """)
    boolean exists(@Param("followerId") Long followerId,
                   @Param("followeeId") Long followeeId);

    /**
     * 新增关注（若已存在可忽略或抛错，可在 SQL 层做唯一约束）
     */
    @Insert("""
                INSERT INTO user_follow (follower_id, followee_id, create_time)
                VALUES (#{followerId}, #{followeeId}, NOW())
                ON DUPLICATE KEY UPDATE followee_id = followee_id
            """)
    void follow(@Param("followerId") Long followerId,
                @Param("followeeId") Long followeeId);

    /**
     * 取消关注
     */
    @Delete("""
                DELETE FROM user_follow
                WHERE follower_id = #{followerId}
                  AND followee_id = #{followeeId}
            """)
    void unfollow(@Param("followerId") Long followerId,
                  @Param("followeeId") Long followeeId);
    
    /**
     * 统计粉丝数（关注该用户的人数）
     */
    @Select("""
                SELECT COUNT(1)
                FROM user_follow
                WHERE followee_id = #{userId}
            """)
    Integer countFollowers(@Param("userId") Long userId);
    
    /**
     * 统计关注数（该用户关注的人数）
     */
    @Select("""
                SELECT COUNT(1)
                FROM user_follow
                WHERE follower_id = #{userId}
            """)
    Integer countFollowing(@Param("userId") Long userId);
}
