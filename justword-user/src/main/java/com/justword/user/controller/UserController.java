package com.justword.user.controller;

import com.justword.common.result.Result;
import com.justword.common.dto.UserDTO;
import com.justword.user.dto.BatchIdsRequest;
import com.justword.user.entity.User;
import com.justword.user.entity.vo.UserProfileVO;
import com.justword.user.mapper.UserFollowMapper;
import com.justword.user.service.IUserService;
import com.justword.user.service.IUserStatisticsIncrementalUpdateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户控制器
 */
@Tag(name = "用户管理", description = "用户资料、关注等接口")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {
    
    private final IUserService userService;
    private final UserFollowMapper userFollowMapper;
    private final IUserStatisticsIncrementalUpdateService statisticsIncrementalService;
    
    @Operation(summary = "获取当前登录用户信息")
    @GetMapping("/me")
    public Result<UserProfileVO> getMyInfo(@RequestHeader("X-User-Id") Long userId) {
        User user = userService.getById(userId);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        // 自己的主页 isFollowing 恒为 false
        return Result.success(UserProfileVO.from(user, false));
    }
    
    @Operation(summary = "根据ID获取用户信息（包含是否已关注）")
    @GetMapping("/profile/{id}")
    public Result<UserProfileVO> getUserById(@PathVariable(name = "id") Long id,
                                             @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.fail("用户不存在");
        }
        boolean isFollowing = false;
        if (currentUserId != null && !currentUserId.equals(id)) {
            isFollowing = userFollowMapper.exists(currentUserId, id);
        }
        return Result.success(UserProfileVO.from(user, isFollowing));
    }
    
    @Operation(summary = "批量获取用户信息（包含是否已关注，请求体示例：{\"ids\":[1,2]}）")
    @PostMapping("/batch-profiles")
    public Result<List<UserProfileVO>> batchGetUsers(@RequestBody(required = false) BatchIdsRequest body,
                                                     @RequestHeader(value = "X-User-Id", required = false) Long currentUserId) {
        List<Long> ids = body != null ? body.getIds() : null;
        if (ids == null || ids.isEmpty()) {
            return Result.success(List.of());
        }
        // 直接从数据库批量查询 User 实体，附加 isFollowing 状态
        List<User> users = userService.listByIds(ids);
        List<UserProfileVO> vos = users.stream().map(u -> {
            boolean isFollowing = false;
            if (currentUserId != null && !currentUserId.equals(u.getId())) {
                isFollowing = userFollowMapper.exists(currentUserId, u.getId());
            }
            return UserProfileVO.from(u, isFollowing);
        }).toList();
        return Result.success(vos);
    }
    
    @Operation(summary = "搜索用户（keyword 可选，未传则返回推荐列表；limit 可选）")
    @GetMapping("/search")
    public Result<List<UserDTO>> searchUsers(@RequestParam(name = "keyword", required = false) String keyword,
                                             @RequestParam(name = "limit", required = false) Integer limit) {
        String key = keyword == null ? "" : keyword;
        Integer li = limit == null ? 0 : limit;
        return Result.success(userService.searchUsers(key, li));
    }
    
    @Operation(summary = "关注用户")
    @PostMapping("/{targetUserId}/follow")
    public Result<Void> follow(@RequestHeader(name = "X-User-Id") Long currentUserId,
                               @PathVariable(name = "targetUserId") Long targetUserId) {
        if (currentUserId.equals(targetUserId)) {
            return Result.fail("不能关注自己");
        }
        // 已关注则直接返回成功，保证幂等
        if (userFollowMapper.exists(currentUserId, targetUserId)) {
            return Result.success();
        }
        userFollowMapper.follow(currentUserId, targetUserId);
        // 更新统计数据：当前用户关注数 +1，被关注用户粉丝数 +1
        statisticsIncrementalService.incrementFollowingCount(currentUserId);
        statisticsIncrementalService.incrementFollowerCount(targetUserId);
        return Result.success();
    }
    
    @Operation(summary = "取消关注用户")
    @DeleteMapping("/{targetUserId}/follow")
    public Result<Void> unfollow(@RequestHeader("X-User-Id") Long currentUserId,
                                 @PathVariable (name = "targetUserId")Long targetUserId) {
        if (currentUserId.equals(targetUserId)) {
            return Result.fail("不能取消关注自己");
        }
        // 只有在原本存在关注关系时才尝试删除并减少统计
        if (userFollowMapper.exists(currentUserId, targetUserId)) {
          userFollowMapper.unfollow(currentUserId, targetUserId);
          statisticsIncrementalService.decrementFollowingCount(currentUserId);
          statisticsIncrementalService.decrementFollowerCount(targetUserId);
        }
        return Result.success();
    }
    
    // 注意：用户相关内容（发布、收藏、点赞）应该直接由前端调用content-service
    // 保持服务解耦：user-service只负责用户信息管理，content-service负责内容相关业务
    
    // ... 其他接口
}
