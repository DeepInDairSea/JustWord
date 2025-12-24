package com.justword.content.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.justword.common.dto.ContentDTO;
import com.justword.common.dto.UserDTO;
import com.justword.common.result.Result;
import com.justword.content.entity.Content;
import com.justword.content.service.IFavoriteService;
import com.justword.feign.UserFeign;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Tag(name = "收藏管理", description = "内容收藏相关接口")
@RestController
@RequestMapping("/favorite")
public class FavoriteController {

    @Autowired
    private IFavoriteService favoriteService;
    
    @Autowired(required = false)
    private UserFeign userFeign;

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
    public Result<IPage<ContentDTO>> getFavoriteContents(
            @RequestHeader(name = "user-Id", required = false) Long userId,
            @RequestParam(name = "page", defaultValue = "1", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "keyword", required = false) String keyword) {
        if (userId == null) {
            return Result.fail("请先登录");
        }
        IPage<Content> contents = favoriteService.getFavoriteContents(userId, page, size, keyword);
        
        // 转换为 ContentDTO 并批量查询用户信息
        Page<ContentDTO> dtoPage = new Page<>(page, size, contents.getTotal());
        if (contents.getRecords() != null && !contents.getRecords().isEmpty()) {
            // 收集所有用户ID并去重
            Set<Long> userIds = contents.getRecords().stream()
                    .map(Content::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            
            // 批量查询用户信息
            Map<Long, UserDTO> userMap = new HashMap<>();
            if (!userIds.isEmpty() && userFeign != null) {
                try {
                    log.info("开始批量查询用户信息，用户ID列表: {}", userIds);
                    UserFeign.BatchUserIdsRequest request = new UserFeign.BatchUserIdsRequest();
                    request.setIds(new ArrayList<>(userIds));
                    Result<List<UserDTO>> userResult = userFeign.batchGetUsers(request);
                    log.info("批量查询用户信息返回结果: {}", userResult);
                    if (userResult != null && userResult.getData() != null && !userResult.getData().isEmpty()) {
                        userMap = userResult.getData().stream()
                                .collect(Collectors.toMap(UserDTO::getId, user -> user, (existing, replacement) -> existing));
                        log.info("批量查询用户信息成功，查询到 {} 个用户，用户ID列表: {}", userMap.size(), userIds);
                        log.info("用户信息映射: {}", userMap.keySet());
                    } else {
                        log.warn("批量查询用户信息返回为空，用户ID列表: {}", userIds);
                    }
                } catch (Exception e) {
                    // 批量查询失败，不影响主流程
                    log.error("批量查询用户信息失败，用户ID列表: {}, 错误: {}", userIds, e.getMessage(), e);
                }
            } else {
                log.warn("跳过批量查询用户信息，userIds为空: {}, userFeign为null: {}", userIds.isEmpty(), userFeign == null);
            }
            Map<Long, UserDTO> userMap1 = userMap;
            // 转换为 ContentDTO 并填充用户信息
            List<ContentDTO> dtoList = contents.getRecords().stream()
                    .map(content -> {
                        ContentDTO dto = new ContentDTO();
                        BeanUtils.copyProperties(content, dto);
                        // 填充用户信息
                        if (content.getUserId() != null) {
                            UserDTO user = userMap1.get(content.getUserId());
                            if (user != null) {
                                dto.setUsername(user.getUsername());
                                dto.setNickname(user.getNickname());
                                dto.setAvatar(user.getAvatar());
                                log.debug("填充用户信息成功，内容ID: {}, 用户ID: {}, 昵称: {}", content.getId(), content.getUserId(), user.getNickname());
                            } else {
                                log.warn("未找到用户信息，内容ID: {}, 用户ID: {}, userMap大小: {}", content.getId(), content.getUserId(), userMap1.size());
                            }
                        } else {
                            log.warn("内容ID: {} 的userId为null", content.getId());
                        }
                        return dto;
                    })
                    .collect(Collectors.toList());
            dtoPage.setRecords(dtoList);
        }
        
        return Result.success(dtoPage);
    }

    @Data
    static class AddFavoriteRequest {
        private Long contentId;
    }

    @Operation(summary = "根据用户ID获取用户收藏的内容详情列表")
    @GetMapping("/user-contents/{userId}")
    public Result<Page<ContentDTO>> getUserFavoriteContents(
            @PathVariable("userId") Long userId,
            @RequestParam(name = "page", defaultValue = "1", required = false) int page,
            @RequestParam(name = "size", defaultValue = "10", required = false) int size,
            @RequestParam(name = "keyword", required = false) String keyword) {
        IPage<Content> contents = favoriteService.getFavoriteContents(userId, page, size, keyword);
        
        // 转换为 ContentDTO 并批量查询用户信息
        Page<ContentDTO> dtoPage = new Page<>(page, size, contents.getTotal());
        if (contents.getRecords() != null && !contents.getRecords().isEmpty()) {
            // 收集所有用户ID并去重
            Set<Long> userIds = contents.getRecords().stream()
                    .map(Content::getUserId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            
            // 批量查询用户信息
            Map<Long, UserDTO> userMap = new HashMap<>();
            if (!userIds.isEmpty() && userFeign != null) {
                try {
                    log.info("开始批量查询用户信息，用户ID列表: {}", userIds);
                    UserFeign.BatchUserIdsRequest request = new UserFeign.BatchUserIdsRequest();
                    request.setIds(new ArrayList<>(userIds));
                    Result<List<UserDTO>> userResult = userFeign.batchGetUsers(request);
                    log.info("批量查询用户信息返回结果: {}", userResult);
                    if (userResult != null && userResult.getData() != null && !userResult.getData().isEmpty()) {
                        userMap = userResult.getData().stream()
                                .collect(Collectors.toMap(UserDTO::getId, user -> user, (existing, replacement) -> existing));
                        log.info("批量查询用户信息成功，查询到 {} 个用户，用户ID列表: {}", userMap.size(), userIds);
                        log.info("用户信息映射: {}", userMap.keySet());
                    } else {
                        log.warn("批量查询用户信息返回为空，用户ID列表: {}", userIds);
                    }
                } catch (Exception e) {
                    // 批量查询失败，不影响主流程
                    log.error("批量查询用户信息失败，用户ID列表: {}, 错误: {}", userIds, e.getMessage(), e);
                }
            } else {
                log.warn("跳过批量查询用户信息，userIds为空: {}, userFeign为null: {}", userIds.isEmpty(), userFeign == null);
            }
            Map<Long, UserDTO> userMap1 = userMap;
            // 转换为 ContentDTO 并填充用户信息
            List<ContentDTO> dtoList = contents.getRecords().stream()
                    .map(content -> {
                        ContentDTO dto = new ContentDTO();
                        BeanUtils.copyProperties(content, dto);
                        // 填充用户信息
                        if (content.getUserId() != null) {
                            UserDTO user = userMap1.get(content.getUserId());
                            if (user != null) {
                                dto.setUsername(user.getUsername());
                                dto.setNickname(user.getNickname());
                                dto.setAvatar(user.getAvatar());
                                log.debug("填充用户信息成功，内容ID: {}, 用户ID: {}, 昵称: {}", content.getId(), content.getUserId(), user.getNickname());
                            } else {
                                log.warn("未找到用户信息，内容ID: {}, 用户ID: {}, userMap大小: {}", content.getId(), content.getUserId(), userMap1.size());
                            }
                        } else {
                            log.warn("内容ID: {} 的userId为null", content.getId());
                        }
                        return dto;
                    })
                    .collect(Collectors.toList());
            dtoPage.setRecords(dtoList);
        }
        
        return Result.success(dtoPage);
    }

    @Data
    static class RemoveFavoriteRequest {
        private Long contentId;
    }
}

