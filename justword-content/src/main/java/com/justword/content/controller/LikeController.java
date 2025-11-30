package com.justword.content.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.justword.common.result.Result;
import com.justword.content.entity.Content;
import com.justword.content.service.ILikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "点赞管理", description = "内容点赞相关接口")
@RestController
@RequestMapping("/like")
public class LikeController {

    @Autowired
    private ILikeService likeService;

    @Operation(summary = "添加点赞")
    @PostMapping("/add")
    public Result<?> addLike(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestBody AddLikeRequest request) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        likeService.addLike(userId, request.getContentId());
        return Result.success();
    }

    @Operation(summary = "取消点赞")
    @PostMapping("/remove")
    public Result<?> removeLike(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestBody RemoveLikeRequest request) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        likeService.removeLike(userId, request.getContentId());
        return Result.success();
    }

    @Operation(summary = "检查是否已点赞")
    @GetMapping("/check")
    public Result<Boolean> checkLike(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestParam("contentId") Long contentId) {
        if (userId == null) {
            return Result.success(false);
        }
        boolean isLiked = likeService.isLiked(userId, contentId);
        return Result.success(isLiked);
    }

    @Operation(summary = "获取内容点赞数量")
    @GetMapping("/count")
    public Result<Long> getLikeCount(@RequestParam("contentId") Long contentId) {
        Long count = likeService.getLikeCount(contentId);
        return Result.success(count);
    }

    @Operation(summary = "获取用户点赞的内容详情列表")
    @GetMapping("/contents")
    public Result<IPage<Content>> getLikeContents(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestParam(name = "page", defaultValue = "1", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "keyword", required = false) String keyword) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        IPage<Content> contents = likeService.getLikeContents(userId, page, size, keyword);
        return Result.success(contents);
    }

    @Data
    static class AddLikeRequest {
        private Long contentId;
    }

    @Data
    static class RemoveLikeRequest {
        private Long contentId;
    }
}

