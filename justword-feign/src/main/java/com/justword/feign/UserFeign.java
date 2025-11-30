package com.justword.feign;

import com.justword.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 用户服务 Feign 客户端
 */
@FeignClient(value = "justword-user")
public interface UserFeign {
    
    @Operation(summary = "刷新用户统计数据")
    @PostMapping("/user/{userId}/statistics/refresh")
    Result<?> refreshUserStatistics(@PathVariable("userId") Long userId);
}



