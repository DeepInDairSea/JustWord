package com.justword.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.content.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 评论 Mapper
 */
@Mapper
public interface CommentMapper extends BaseMapper<Comment> {
    
    /**
     * 获取热点评论（按热度排序）
     * 热度计算公式：score = like_count * 3 + (子评论数) * 7
     * @param contentId 内容ID
     * @param count 返回数量
     * @return 热点评论列表
     */
    @Select("SELECT c.*, " +
            "COALESCE(c.like_count, 0) * 3 + COALESCE(reply_counts.reply_count, 0) * 7 AS hot_score " +
            "FROM comment c " +
            "LEFT JOIN ( " +
            "  SELECT parent_id, COUNT(*) AS reply_count " +
            "  FROM comment " +
            "  WHERE parent_id IS NOT NULL " +
            "  GROUP BY parent_id " +
            ") reply_counts ON c.id = reply_counts.parent_id " +
            "WHERE c.content_id = #{contentId} AND c.parent_id IS NULL " +
            "ORDER BY hot_score DESC, c.create_time DESC " +
            "LIMIT #{count}")
    List<Comment> selectHotComments(@Param("contentId") Long contentId, @Param("count") Integer count);
    
    /**
     * 获取评论的子评论数量
     * @param commentId 评论ID
     * @return 子评论数量
     */
    @Select("SELECT COUNT(*) FROM comment WHERE parent_id = #{commentId}")
    Integer getReplyCount(@Param("commentId") Long commentId);
}





