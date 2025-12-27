package com.justword.content.controller;

import com.justword.common.result.Result;
import com.justword.content.service.IFavoriteService;
import com.justword.content.service.ILikeService;
import com.justword.content.service.ICommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 互动统一接口控制器
 * 提供统一的点赞、收藏等互动操作接口
 */
@Slf4j
@Tag(name = "互动管理", description = "统一互动操作接口")
@RestController
@RequestMapping("/interactions")
@Validated
public class InteractionController {

    @Autowired
    private ILikeService likeService;

    @Autowired
    private IFavoriteService favoriteService;

    @Autowired
    private ICommentService commentService;

    /**
     * 批量获取互动统计
     * POST /api/interactions/batch-stats
     * 请求体：{ "contentIds": [1, 2, 3] }
     * 响应：{ "1": { "likeCount": 10, "commentCount": 5, "favoriteCount": 3, "hasLiked": true, "hasFavorited": false } }
     */
    @Operation(summary = "批量获取互动统计")
    @PostMapping("/batch-stats")
    public Result<Map<String, InteractionStatsDTO>> batchGetInteractionStats(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestBody @Validated BatchStatsRequest request) {

        List<Long> contentIds = request.getContentIds();
        if (contentIds == null || contentIds.isEmpty()) {
            return Result.success(new HashMap<>());
        }

        // 限制最多50个
        if (contentIds.size() > 50) {
            contentIds = contentIds.subList(0, 50);
        }

        Map<String, InteractionStatsDTO> result = new HashMap<>();

        // 批量获取点赞状态和数量
        Map<Long, Boolean> likeStatus = likeService.batchCheckLiked(userId, contentIds);
        Map<Long, Long> likeCounts = likeService.batchGetLikeCounts(contentIds);

        // 批量获取收藏状态和数量
        Map<Long, Boolean> favoriteStatus = favoriteService.batchCheckFavorited(userId, contentIds);
        Map<Long, Long> favoriteCounts = favoriteService.batchGetFavoriteCounts(contentIds);

        // 批量获取评论数量
        Map<Long, Integer> commentCountsMap = commentService.batchGetCommentCount(contentIds);
        Map<Long, Long> commentCounts = commentCountsMap.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> e.getValue().longValue()));

        // 组装结果
        for (Long contentId : contentIds) {
            InteractionStatsDTO stats = new InteractionStatsDTO();
            stats.setLikeCount(likeCounts.getOrDefault(contentId, 0L).intValue());
            stats.setCommentCount(commentCounts.getOrDefault(contentId, 0L).intValue());
            stats.setFavoriteCount(favoriteCounts.getOrDefault(contentId, 0L).intValue());
            stats.setHasLiked(likeStatus.getOrDefault(contentId, false));
            stats.setHasFavorited(favoriteStatus.getOrDefault(contentId, false));
            result.put(contentId.toString(), stats);
        }

        return Result.success(result);
    }

    @Data
    static class BatchStatsRequest {
        @NotNull(message = "内容ID列表不能为空")
        private List<Long> contentIds;
    }

    @Data
    static class InteractionStatsDTO {
        private Integer likeCount;
        private Integer commentCount;
        private Integer favoriteCount;
        private Boolean hasLiked;
        private Boolean hasFavorited;
    }
}

