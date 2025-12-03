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
}



