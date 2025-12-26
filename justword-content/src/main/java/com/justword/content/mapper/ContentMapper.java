package com.justword.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.content.entity.Content;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 内容 Mapper
 */
@Mapper
public interface ContentMapper extends BaseMapper<Content> {
    
    /**
     * 批量增加浏览量
     * @param contentIds 内容ID列表
     */
    @Update("<script>" +
            "UPDATE content SET view_count = view_count + 1 WHERE id IN " +
            "<foreach collection='contentIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            "</script>")
    void batchIncrementViewCount(@Param("contentIds") List<Long> contentIds);
    
    /**
     * 增量更新点赞数（只更新like_count字段，避免更新其他字段）
     * @param contentId 内容ID
     * @param increment 增量（正数表示增加，负数表示减少）
     */
    @Update("UPDATE content SET like_count = COALESCE(like_count, 0) + #{increment}, update_time = NOW() WHERE id = #{contentId}")
    void incrementLikeCount(@Param("contentId") Long contentId, @Param("increment") Integer increment);
    
    /**
     * 增量更新评论数（只更新comment_count字段）
     * @param contentId 内容ID
     * @param increment 增量（正数表示增加，负数表示减少）
     */
    @Update("UPDATE content SET comment_count = COALESCE(comment_count, 0) + #{increment}, update_time = NOW() WHERE id = #{contentId}")
    void incrementCommentCount(@Param("contentId") Long contentId, @Param("increment") Integer increment);
    
    /**
     * 增量更新收藏数（只更新favorite_count字段）
     * @param contentId 内容ID
     * @param increment 增量（正数表示增加，负数表示减少）
     */
    @Update("UPDATE content SET favorite_count = COALESCE(favorite_count, 0) + #{increment}, update_time = NOW() WHERE id = #{contentId}")
    void incrementFavoriteCount(@Param("contentId") Long contentId, @Param("increment") Integer increment);
}



