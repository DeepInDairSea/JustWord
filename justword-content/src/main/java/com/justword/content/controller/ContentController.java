package com.justword.content.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.justword.common.dto.ContentDTO;
import com.justword.common.result.Result;
import com.justword.content.entity.Content;
import com.justword.content.service.IContentService;
import com.justword.content.service.IFavoriteService;
import com.justword.content.service.ILikeService;
import com.justword.content.util.EsDBCreateOnConstruction;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Null;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 内容控制器
 */
@Slf4j
@Tag(name = "内容管理", description = "文字片段（只言）的 CRUD 接口")
@RestController
@RequestMapping("/content")
//@RequiredArgsConstructor
public class ContentController {

    //    private final ContentService contentService;
    @Autowired
    private IContentService contentServiceImpl;

    @Autowired
    private EsDBCreateOnConstruction esDBCreateOnConstruction;

    @Autowired
    private IFavoriteService favoriteService;

    @Autowired
    private ILikeService likeService;

    @Operation(summary = "创建内容")
    @PostMapping("/create")
    public Result<Content> createContent(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated CreateContentRequest request) {
        return Result.success(contentServiceImpl.createContent(userId, request.getText()));
    }

    @Operation(summary = "分页查询内容列表")
    @GetMapping("/list")
    public Result<Page<ContentDTO>> getContentList(
            @RequestParam(name = "page", defaultValue = "1", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "sortBy", required = false) String sortBy,
            @RequestParam(name = "sortOrder", required = false) String sortOrder) {
        // 统一走服务层，服务层中会根据 keyword 选择 ES 或数据库查询
        Page<ContentDTO> dtoPage = contentServiceImpl.getContentList(page, size, keyword, startDate, endDate, sortBy, sortOrder);
        return Result.success(dtoPage);
    }

    @Operation(summary = "获取内容详情")
    @GetMapping("/detail/{id}")
    public Result<ContentDTO> getContentById(@PathVariable(name = "id") Long id) {
        return Result.success(contentServiceImpl.getContentById(id));
    }

    @Operation(summary = "更新内容")
    @PutMapping("/{id}")
    public Result<ContentDTO> updateContent(
            @PathVariable(name = "id") Long id,
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody @Validated UpdateContentRequest request) {
        return Result.success(contentServiceImpl.updateContent(id, userId, request.getText()));
    }

    @Operation(summary = "删除内容")
    @DeleteMapping("/{id}")
    public Result<Null> deleteContent(
            @PathVariable(name = "id") Long id,
            @RequestHeader("X-User-Id") Long userId) {
        contentServiceImpl.deleteContent(id, userId);
        return Result.success();
    }

    @Data
    static class CreateContentRequest {
        @NotBlank(message = "内容不能为空")
        private String text;
    }

    @Data
    static class UpdateContentRequest {
        @NotBlank(message = "内容不能为空")
        private String text;
    }

    @Operation(summary = "获取用户内容流")
    @GetMapping("/contents")
    public Result<Page<ContentDTO>> selectByUserId(
            @RequestHeader(name = "user-id") String id,
            @RequestParam(required = false, name = "page", defaultValue = "1") Integer page,
            @RequestParam(required = false, name = "size", defaultValue = "10") Integer size,
            @RequestParam(required = false, name = "keyword") String keyword) {
        // 统一走服务层，服务层中会根据 keyword 选择 ES 或数据库查询
        Page<ContentDTO> dtoPage = contentServiceImpl.getUserContentList(Long.valueOf(id), page, size, keyword);
        return Result.success(dtoPage);
    }

    @GetMapping("init")
    public void initializeEsDatabase() {
        esDBCreateOnConstruction.initializeEsDatabase();
        log.info("initialize es database successfully");
    }

    @Operation(summary = "统计用户发布的内容数量")
    @GetMapping("/statistics/count/{userId}")
    public Result<Long> countByUserId(@PathVariable(name = "userId") Long userId) {
        return Result.success(contentServiceImpl.countByUserId(userId));
    }

    @Operation(summary = "统计用户获得的总点赞数")
    @GetMapping("/statistics/like-sum/{userId}")
    public Result<Long> sumLikeCountByUserId(@PathVariable(name = "userId") Long userId) {
        return Result.success(contentServiceImpl.sumLikeCountByUserId(userId));
    }

    @Operation(summary = "统计用户获得的总浏览量")
    @GetMapping("/statistics/view-sum/{userId}")
    public Result<Long> sumViewCountByUserId(@PathVariable(name = "userId") Long userId) {
        return Result.success(contentServiceImpl.sumViewCountByUserId(userId));
    }

    @Operation(summary = "统计用户内容被收藏的总数")
    @GetMapping("/statistics/favorite-sum/{userId}")
    public Result<Long> sumFavoriteCountByUserId(@PathVariable(name = "userId") Long userId) {
        return Result.success(contentServiceImpl.sumFavoriteCountByUserId(userId));
    }

    @Operation(summary = "统计用户内容收到的评论总数")
    @GetMapping("/statistics/comment-sum/{userId}")
    public Result<Long> sumCommentCountByUserId(@PathVariable(name = "userId") Long userId) {
        return Result.success(contentServiceImpl.sumCommentCountByUserId(userId));
    }

    @Operation(summary = "统计用户收藏的内容数量")
    @GetMapping("/statistics/my-favorite-count/{userId}")
    public Result<Long> countUserFavorites(@PathVariable Long userId) {
        return Result.success(favoriteService.countUserFavorites(userId));
    }

    @Operation(summary = "统计用户点赞的内容数量")
    @GetMapping("/statistics/my-like-count/{userId}")
    public Result<Long> countUserLikes(@PathVariable Long userId) {
        return Result.success(likeService.countUserLikes(userId));
    }

    @Operation(summary = "根据用户ID分页查询用户发布的内容")
    @GetMapping("/user-contents/{userId}")
    public Result<Page<ContentDTO>> getUserContentListByUserId(
            @PathVariable("userId") Long userId,
            @RequestParam(name = "page", defaultValue = "1", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "keyword", required = false) String keyword,
            @RequestParam(name = "startDate", required = false) String startDate,
            @RequestParam(name = "endDate", required = false) String endDate,
            @RequestParam(name = "sortBy", required = false) String sortBy,
            @RequestParam(name = "sortOrder", required = false) String sortOrder) {
        Page<ContentDTO> dtoPage = contentServiceImpl.getUserContentList(userId, page, size, keyword);
        return Result.success(dtoPage);
    }
}
