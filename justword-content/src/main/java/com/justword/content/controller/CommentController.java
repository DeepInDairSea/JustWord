package com.justword.content.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.justword.common.result.Result;
import com.justword.content.entity.Comment;
import com.justword.content.service.ICommentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 评论控制器
 */
@Slf4j
@Tag(name = "评论管理", description = "评论的 CRUD 接口")
@RestController
@RequestMapping("/comment")
public class CommentController {
    
    @Autowired
    private ICommentService commentService;
    
    @Operation(summary = "添加评论")
    @PostMapping("/add")
    public Result<Comment> addComment(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated AddCommentRequest request) {
        Comment comment = commentService.addComment(
            userId, 
            request.getContentId(), 
            request.getText(), 
            request.getParentId()
        );
        return Result.success(comment);
    }
    
    @Operation(summary = "删除评论")
    @DeleteMapping("/{commentId}")
    public Result<Void> deleteComment(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable(name = "commentId") Long commentId) {
        commentService.deleteComment(userId, commentId);
        return Result.success();
    }
    
    @Operation(summary = "获取内容的评论列表")
    @GetMapping("/list")
    public Result<Page<Comment>> getComments(
            @RequestParam @NotNull Long contentId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Page<Comment> comments = commentService.getCommentsByContentId(contentId, page, size);
        return Result.success(comments);
    }
    
    @Operation(summary = "获取内容的最新评论（用于首页预览）")
    @GetMapping("/latest")
    public Result<List<Comment>> getLatestComments(
            @RequestParam @NotNull Long contentId,
            @RequestParam(defaultValue = "2") Integer limit) {
        List<Comment> comments = commentService.getLatestComments(contentId, limit);
        return Result.success(comments);
    }
    
    @Operation(summary = "获取评论的回复列表")
    @GetMapping("/replies")
    public Result<Page<Comment>> getReplies(
            @RequestParam @NotNull Long parentId,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer size) {
        Page<Comment> replies = commentService.getRepliesByParentId(parentId, page, size);
        return Result.success(replies);
    }
    
    @Operation(summary = "点赞评论")
    @PostMapping("/{commentId}/like")
    public Result<Void> likeComment(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable(name = "commentId") Long commentId) {
        commentService.likeComment(userId, commentId);
        return Result.success();
    }
    
    @Operation(summary = "取消点赞评论")
    @PostMapping("/{commentId}/unlike")
    public Result<Void> unlikeComment(
            @RequestHeader("X-User-Id") Long userId,
            @PathVariable(name = "commentId") Long commentId) {
        commentService.unlikeComment(userId, commentId);
        return Result.success();
    }
    
    @Operation(summary = "批量检查评论点赞状态")
    @PostMapping("/batch-check-liked")
    public Result<Map<Long, Boolean>> batchCheckLiked(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody BatchCheckRequest request) {
        Map<Long, Boolean> result = commentService.batchCheckLiked(userId, request.getCommentIds());
        return Result.success(result);
    }
    
    @Operation(summary = "获取评论数量")
    @GetMapping("/count")
    public Result<Integer> getCommentCount(@RequestParam @NotNull Long contentId) {
        Integer count = commentService.getCommentCount(contentId);
        return Result.success(count);
    }
    
    @Operation(summary = "批量获取评论数量")
    @PostMapping("/batch-count")
    public Result<Map<Long, Integer>> batchGetCommentCount(@RequestBody BatchCountRequest request) {
        Map<Long, Integer> result = commentService.batchGetCommentCount(request.getContentIds());
        return Result.success(result);
    }
    
    // 请求DTO
    @Data
    public static class AddCommentRequest {
        @NotNull(message = "内容ID不能为空")
        private Long contentId;
        
        @NotBlank(message = "评论内容不能为空")
        private String text;
        
        private Long parentId; // 可选，用于回复
    }
    
    @Data
    public static class BatchCheckRequest {
        @NotNull(message = "评论ID列表不能为空")
        private List<Long> commentIds;
    }
    
    @Data
    public static class BatchCountRequest {
        @NotNull(message = "内容ID列表不能为空")
        private List<Long> contentIds;
    }
}

