package com.justword.feign;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.pagehelper.PageInfo;
import com.justword.common.result.Result;
import com.justword.feign.entity.Content;
import com.justword.feign.entity.ContentEntity;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

//TODO fallback
@FeignClient(value = "justword-content")
public interface ContentFeign {
    @Operation(summary = "获取用户内容流")
    @GetMapping("/content/contents")
    Result<PageInfo<Content>> selectByUserId(@RequestParam(required = false, name = "page",defaultValue = "1") Integer page,
                                             @RequestParam(required = false, name = "size",defaultValue = "10")Integer size);
}
