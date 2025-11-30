package com.justword.message.controller;

import com.justword.common.result.Result;
import com.justword.message.service.IUserConnectionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 用户连接控制器
 */
@Tag(name = "用户连接管理", description = "用户在线状态相关接口")
@RestController
@RequestMapping("/connection")
@RequiredArgsConstructor
public class UserConnectionController {
    
    private final IUserConnectionService userConnectionService;
    
    @Operation(summary = "检查用户是否在线")
    @GetMapping("/online/{userId}")
    public Result<Boolean> isUserOnline(@PathVariable("userId") Long userId) {
        boolean online = userConnectionService.isUserOnline(userId);
        return Result.success(online);
    }
    
    @Operation(summary = "更新最后活跃时间")
    @PostMapping("/heartbeat")
    public Result<?> heartbeat(@RequestHeader(name = "user-id") Long userId) {
        userConnectionService.updateLastActiveTime(userId);
        return Result.success();
    }
}



