package com.justword.content.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.content.entity.Content;
import com.justword.content.entity.UserLike;

import java.util.List;
import java.util.Map;

public interface ILikeService extends IService<UserLike> {
    void addLike(Long userId, Long contentId);
    void removeLike(Long userId, Long contentId);
    boolean isLiked(Long userId, Long contentId);
    Long getLikeCount(Long contentId);
    void deleteByContentId(Long contentId);
    void deleteByUserId(Long userId);
    Page<Content> getLikeContents(Long userId, int page, int size, String keyword);
    Map<Long, Boolean> batchCheckLiked(Long userId, List<Long> contentIds);
    Map<Long, Long> batchGetLikeCounts(List<Long> contentIds);
    Long countUserLikes(Long userId);
}

