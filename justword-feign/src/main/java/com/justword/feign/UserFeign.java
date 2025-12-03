package com.justword.feign;

import com.justword.common.dto.UserDTO;
import com.justword.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import lombok.Data;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户服务 Feign 客户端
 */
@FeignClient(value = "justword-user")
public interface UserFeign {
    
    @Operation(summary = "刷新用户统计数据")
    @PostMapping("/user/{userId}/statistics/refresh")
    Result<?> refreshUserStatistics(@PathVariable("userId") Long userId);
    
    @Operation(summary = "批量获取用户信息（UserDTO）")
    @PostMapping("/user/batch")
    Result<List<UserDTO>> batchGetUsers(@RequestBody BatchUserIdsRequest request);
    
    @Data
    class BatchUserIdsRequest {
        private List<Long> ids;
    }
}





