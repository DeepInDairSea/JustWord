package com.justword.feign;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.justword.common.dto.ContentDTO;
import com.justword.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

//TODO fallback
@FeignClient(value = "justword-content")
public interface ContentFeign {
    @Operation(summary = "获取用户内容流")
    @GetMapping("/content/contents")
    Result<Page<ContentDTO>> selectByUserId(@RequestParam(required = false, name = "page",defaultValue = "1") Integer page,
                                            @RequestParam(required = false, name = "size",defaultValue = "10")Integer size);
    
    @Operation(summary = "统计用户发布的内容数量")
    @GetMapping("/content/statistics/count/{userId}")
    Result<Long> countByUserId(@PathVariable("userId") Long userId);
    
    @Operation(summary = "统计用户获得的总点赞数")
    @GetMapping("/content/statistics/like-sum/{userId}")
    Result<Long> sumLikeCountByUserId(@PathVariable("userId") Long userId);
    
    @Operation(summary = "统计用户获得的总浏览量")
    @GetMapping("/content/statistics/view-sum/{userId}")
    Result<Long> sumViewCountByUserId(@PathVariable("userId") Long userId);
    
    @Operation(summary = "统计用户内容被收藏的总数")
    @GetMapping("/content/statistics/favorite-sum/{userId}")
    Result<Long> sumFavoriteCountByUserId(@PathVariable("userId") Long userId);
    
    @Operation(summary = "统计用户内容收到的评论总数")
    @GetMapping("/content/statistics/comment-sum/{userId}")
    Result<Long> sumCommentCountByUserId(@PathVariable("userId") Long userId);
    
    @Operation(summary = "统计用户收藏的内容数量")
    @GetMapping("/content/statistics/my-favorite-count/{userId}")
    Result<Long> countUserFavorites(@PathVariable("userId") Long userId);
    
    @Operation(summary = "统计用户点赞的内容数量")
    @GetMapping("/content/statistics/my-like-count/{userId}")
    Result<Long> countUserLikes(@PathVariable("userId") Long userId);
}
