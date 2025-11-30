package com.justword.content.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.justword.content.entity.Content;
import org.apache.ibatis.annotations.Mapper;

/**
 * 内容 Mapper
 */
@Mapper
public interface ContentMapper extends BaseMapper<Content> {
}

