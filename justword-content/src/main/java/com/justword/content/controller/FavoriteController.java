package com.justword.content.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.justword.common.result.Result;
import com.justword.content.entity.Content;
import com.justword.content.service.IFavoriteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "收藏管理", description = "内容收藏相关接口")
@RestController
@RequestMapping("/favorite")
public class FavoriteController {

    @Autowired
    private IFavoriteService favoriteService;

    @Operation(summary = "添加收藏")
    @PostMapping("/add")
    public Result<?> addFavorite(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestBody AddFavoriteRequest request) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        favoriteService.addFavorite(userId, request.getContentId());
        return Result.success();
    }

    @Operation(summary = "取消收藏")
    @PostMapping("/remove")
    public Result<?> removeFavorite(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestBody RemoveFavoriteRequest request) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        favoriteService.removeFavorite(userId, request.getContentId());
        return Result.success();
    }

    @Operation(summary = "检查是否已收藏")
    @GetMapping("/check")
    public Result<Boolean> checkFavorite(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestParam("contentId") Long contentId) {
        if (userId == null) {
            return Result.success(false);
        }
        boolean isFavorited = favoriteService.isFavorited(userId, contentId);
        return Result.success(isFavorited);
    }

    @Operation(summary = "获取内容收藏数量")
    @GetMapping("/count")
    public Result<Long> getFavoriteCount(@RequestParam("contentId") Long contentId) {
        Long count = favoriteService.getFavoriteCount(contentId);
        return Result.success(count);
    }

    @Operation(summary = "获取用户收藏的内容详情列表")
    @GetMapping("/contents")
    public Result<IPage<Content>> getFavoriteContents(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestParam(name = "page", defaultValue = "1", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "keyword", required = false) String keyword) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        IPage<Content> contents = favoriteService.getFavoriteContents(userId, page, size, keyword);
        return Result.success(contents);
    }

    @Data
    static class AddFavoriteRequest {
        private Long contentId;
    }

    @Data
    static class RemoveFavoriteRequest {
        private Long contentId;
    }
}

