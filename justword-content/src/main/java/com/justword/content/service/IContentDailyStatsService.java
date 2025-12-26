package com.justword.content.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 内容每日统计服务接口
 */
public interface IContentDailyStatsService {
    
    /**
     * 记录内容访问（增加当日访问量）
     */
    void recordContentView(Long contentId);
    
    /**
     * 记录内容点赞（增加当日点赞数）
     */
    void recordContentLike(Long contentId);
    
    /**
     * 记录内容收藏（增加当日收藏数）
     */
    void recordContentFavorite(Long contentId);
    
    /**
     * 获取最近一天的热点内容（按访问量排序）
     */
    List<Map<String, Object>> getHotContentsToday(int limit);
    
    /**
     * 获取最近一天的热门作者（按总访问量排序）
     */
    List<Map<String, Object>> getHotAuthorsToday(int limit);
    
    /**
     * 逻辑删除超出100条的热点数据（用于年度热点报告）
     */
    void markExcessAsDeleted();
}

