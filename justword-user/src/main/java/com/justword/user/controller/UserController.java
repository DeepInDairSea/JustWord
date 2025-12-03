package com.justword.user.controller;

import com.github.pagehelper.PageInfo;
import com.justword.common.dto.UserDTO;
import com.justword.common.result.Result;
import com.justword.user.entity.vo.ContentVO;
import com.justword.user.entity.vo.UserProfileVO;
import com.justword.user.service.IUserContentService;
import com.justword.user.service.IUserService;
import com.justword.user.service.IUserStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户控制器
 */
@Tag(name = "用户管理", description = "用户信息查询和更新接口")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final IUserService userService;

    private final IUserContentService userContentService;

    private final IUserStatisticsService userStatisticsService;

    @Operation(summary = "获取当前用户信息")
    @GetMapping("/me")
    public Result<UserDTO> getCurrentUser(@RequestHeader("X-User-Id") Long userId) {
        return Result.success(userService.getUserById(userId));
    }

    @Operation(summary = "根据ID获取用户信息")
    @GetMapping("/{id}")
    public Result<UserDTO> getUserById(@PathVariable(name = "id") Long id) {
        return Result.success(userService.getUserById(id));
    }

    @Operation(summary = "根据用户名获取用户信息")
    @GetMapping("/username/{username}")
    public Result<UserDTO> getUserByUsername(@PathVariable String username) {
        return Result.success(userService.getUserByUsername(username));
    }

    @Operation(summary = "更新用户信息")
    @PutMapping("/me")
    public Result<UserDTO> updateUser(
            @RequestHeader("X-User-Id") Long userId,
            @RequestBody UserDTO userDTO) {
        return Result.success(userService.updateUser(userId, userDTO));
    }

    @GetMapping("/profile/{id}")
    public Result<UserProfileVO> getUserProfile(@PathVariable(name = "id") Long id) {
        return Result.success(userService.getUserProfile(id));
    }

    @PostMapping("/{id}/follow")
    public Result<Void> follow(@PathVariable(name = "id") Long id) {
        userService.followUser(id);
        return Result.success();
    }

    @DeleteMapping("/{id}/follow")
    public Result<Void> unfollow(@PathVariable(name = "id") Long id) {
        userService.unfollowUser(id);
        return Result.success();
    }

    @Operation(summary = "批量获取用户档案信息（含是否已关注）")
    @PostMapping("/batch-profiles")
    public Result<List<UserProfileVO>> batchGetUserProfiles(
            @RequestBody BatchUserIdsRequest request,
            @RequestHeader(name = "user-id", required = false) Long currentUserId) {
        return Result.success(userService.batchGetUserProfiles(request.getIds(), currentUserId));
    }
    
    @Operation(summary = "批量获取用户基本信息（UserDTO）")
    @PostMapping("/batch")
    public Result<List<UserDTO>> batchGetUsers(@RequestBody BatchUserIdsRequest request) {
        return Result.success(userService.batchGetUsers(request.getIds()));
    }

    //    @GetMapping("/contents/{id}/")
    @GetMapping("/contents")
    public Result<PageInfo<ContentVO>> listUserContents(
            @RequestParam(name = "id") Long id,
            @RequestParam(name = "page", defaultValue = "1") Integer page,
            @RequestParam(name = "size", defaultValue = "10") Integer size) {
        return userContentService.listUserContents(id, page, size);
    }

    @lombok.Data
    static class BatchUserIdsRequest {
        private java.util.List<Long> ids;
    }

//    @Operation(summary = "获取用户统计数据")
//    @GetMapping("/{id}/statistics")
//    public Result<UserStatisticsVO> getUserStatistics(@PathVariable(name = "id") Long id) {
//        return Result.success(userStatisticsService.getUserStatistics(id));
//    }

//    @Operation(summary = "刷新用户统计数据")
//    @PostMapping("/{id}/statistics/refresh")
//    public Result<UserStatisticsVO> refreshUserStatistics(@PathVariable(name = "id") Long id) {
//        return Result.success(userStatisticsService.refreshUserStatistics(id));
//    }

}



