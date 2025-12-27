package com.justword.system.controller;

import com.justword.common.dto.UserDTO;
import com.justword.common.result.Result;
import com.justword.system.service.UserCacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "后台管理 - 用户缓存", description = "提供后台操作，将 MySQL 用户加载到 Redis")
@RestController
@RequestMapping("/admin/cache")
@RequiredArgsConstructor
public class AdminUserCacheController {

    private final UserCacheService userCacheService;

    @Operation(summary = "加载 MySQL 用户数据到 Redis")
    @GetMapping("/users/load")
    public Result<List<UserDTO>> loadUsersToRedis() {
        return Result.success(userCacheService.loadUsersToCache());
    }
}










