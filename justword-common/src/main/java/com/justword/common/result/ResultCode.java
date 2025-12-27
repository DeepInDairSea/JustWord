package com.justword.common.result;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 响应码枚举
 */
@Getter
@AllArgsConstructor
public enum ResultCode {
    
    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),
    
    // 认证相关 401
    UNAUTHORIZED(401, "未授权，请先登录"),
    TOKEN_INVALID(401, "Token 无效或已过期"),
    TOKEN_EXPIRED(401, "Token 已过期"),
    
    // 权限相关 403
    FORBIDDEN(403, "无权限访问"),
    
    // 参数相关 400
    PARAM_ERROR(400, "参数错误"),
    PARAM_MISSING(400, "缺少必要参数"),
    
    // 业务相关
    USER_NOT_FOUND(404, "用户不存在"),
    USER_ALREADY_EXISTS(409, "用户已存在"),
    USERNAME_OR_PASSWORD_ERROR(401, "用户名或密码错误"),
    
    CONTENT_NOT_FOUND(404, "内容不存在"),
    
    // 限流相关 429
    RATE_LIMIT_EXCEEDED(429, "请求过于频繁，请稍后再试");
    
    private final Integer code;
    private final String message;
}




















