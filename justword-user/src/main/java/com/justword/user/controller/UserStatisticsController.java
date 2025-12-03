package com.justword.user.controller;

import com.justword.common.result.Result;
import com.justword.user.entity.vo.UserStatisticsVO;
import com.justword.user.service.IUserStatisticsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 用户统计数据控制器
 */
@Tag(name = "用户统计", description = "用户统计数据相关接口")
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserStatisticsController {
    
    private final IUserStatisticsService userStatisticsService;
    
    @Operation(summary = "获取用户统计数据")
    @GetMapping("/{userId}/statistics")
    public Result<UserStatisticsVO> getUserStatistics(@PathVariable(name = "userId") Long userId) {
        return Result.success(userStatisticsService.getUserStatistics(userId));
    }
    
    @Operation(summary = "刷新用户统计数据")
    @PostMapping("/{userId}/statistics/refresh")
    public Result<UserStatisticsVO> refreshUserStatistics(@PathVariable(name = "userId") Long userId) {
        return Result.success(userStatisticsService.refreshUserStatistics(userId));
    }
    
    @Operation(summary = "批量获取用户统计数据")
    @PostMapping("/statistics/batch")
    public Result<Map<Long, UserStatisticsVO>> batchGetUserStatistics(@RequestBody List<Long> userIds) {
        return Result.success(userStatisticsService.batchGetUserStatistics(userIds));
    }
}





