package com.justword.content.service;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.common.dto.ContentDTO;
import com.justword.content.entity.Content;

import java.util.List;


public interface IContentService extends IService<Content> {
    Content createContent(Long userId, String text);
    Page<ContentDTO> getContentList(int page, int size, String keyword, String startDate, String endDate, String sortBy, String sortOrder);
    Page<ContentDTO> getUserContentList(Long userId, int page, int size, String keyword);
    ContentDTO getContentById(Long id);
    ContentDTO updateContent(Long id, Long userId, String text);
    void deleteContent(Long id, Long userId);
    void incrementViewCount(Long id);
    void batchIncrementViewCount(List<Long> contentIds);
    void cascadeDeleteByUserId(Long userId);
    
    // 统计数据相关方法
    Long countByUserId(Long userId);
    Long sumLikeCountByUserId(Long userId);
    Long sumViewCountByUserId(Long userId);
    Long sumFavoriteCountByUserId(Long userId);
    Long sumCommentCountByUserId(Long userId);
}
