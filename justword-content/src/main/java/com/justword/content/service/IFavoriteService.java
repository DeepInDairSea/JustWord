package com.justword.content.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.service.IService;
import com.justword.content.entity.Content;
import com.justword.content.entity.UserContent;

import java.util.List;
import java.util.Map;

public interface IFavoriteService extends IService<UserContent> {
    void addFavorite(Long userId, Long contentId);
    void removeFavorite(Long userId, Long contentId);
    boolean isFavorited(Long userId, Long contentId);
    IPage<UserContent> getUserFavorites(Long userId, int page, int size);
    Long getFavoriteCount(Long contentId);
    void deleteByContentId(Long contentId);
    void deleteByUserId(Long userId);
    IPage<Content> getFavoriteContents(Long userId, int page, int size, String keyword);
    Map<Long, Boolean> batchCheckFavorited(Long userId, List<Long> contentIds);
    Map<Long, Long> batchGetFavoriteCounts(List<Long> contentIds);
    Long countUserFavorites(Long userId);
}

