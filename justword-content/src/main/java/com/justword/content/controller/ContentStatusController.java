package com.justword.content.controller;

import com.justword.common.result.Result;
import com.justword.content.service.IFavoriteService;
import com.justword.content.service.ILikeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "内容状态管理", description = "批量查询内容点赞和收藏状态接口")
@RestController
@RequestMapping("/content/status")
public class ContentStatusController {

    @Autowired
    private IFavoriteService favoriteService;
    @Autowired
    private ILikeService likeService;

    @Operation(summary = "批量获取内容点赞和收藏状态及数量")
    @PostMapping("/batch")
    public Result<ContentStatusResponse> batchGetContentStatus(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestBody BatchContentStatusRequest request) {

        List<Long> contentIds = request.getContentIds();
        if (contentIds == null || contentIds.isEmpty()) {
            return Result.success(new ContentStatusResponse());
        }

        Map<Long, Boolean> favoriteStatus = favoriteService.batchCheckFavorited(userId, contentIds);
        Map<Long, Long> favoriteCounts = favoriteService.batchGetFavoriteCounts(contentIds);
        Map<Long, Boolean> likeStatus = likeService.batchCheckLiked(userId, contentIds);
        Map<Long, Long> likeCounts = likeService.batchGetLikeCounts(contentIds);

        return Result.success(new ContentStatusResponse(favoriteStatus, likeStatus, favoriteCounts, likeCounts));
    }

    @Data
    static class BatchContentStatusRequest {
        private List<Long> contentIds;
    }

    @Data
    static class ContentStatusResponse {
        private Map<Long, Boolean> favoriteStatus;
        private Map<Long, Boolean> likeStatus;
        private Map<Long, Long> favoriteCounts;
        private Map<Long, Long> likeCounts;

        public ContentStatusResponse() {
        }

        public ContentStatusResponse(Map<Long, Boolean> favoriteStatus, Map<Long, Boolean> likeStatus, Map<Long, Long> favoriteCounts, Map<Long, Long> likeCounts) {
            this.favoriteStatus = favoriteStatus;
            this.likeStatus = likeStatus;
            this.favoriteCounts = favoriteCounts;
            this.likeCounts = likeCounts;
        }
    }
}
