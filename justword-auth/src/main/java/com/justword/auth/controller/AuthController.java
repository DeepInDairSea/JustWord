package com.justword.auth.controller;

import com.justword.auth.service.AuthService;
import com.justword.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 认证控制器
 */
@Tag(name = "认证管理", description = "用户注册、登录、Token 刷新等接口")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {
    
    private final AuthService authService;
    
    @Operation(summary = "用户注册")
    @PostMapping("/register")
    public Result<?> register(@RequestBody @Validated RegisterRequest request) {
        return Result.success(authService.register(
                request.getUsername(),
                request.getPassword(),
                request.getNickname()
        ));
    }
    
    @Operation(summary = "用户/管理员登录，loginType 可选：USER / ADMIN")
    @PostMapping("/login")
    public Result<?> login(@RequestBody @Validated LoginRequest request) {
        return Result.success(authService.login(
                request.getUsername(),
                request.getPassword(),
                request.getLoginType()
        ));
    }
    
    @Operation(summary = "刷新 Token")
    @PostMapping("/refresh")
    public Result<?> refreshToken(@RequestBody @Validated RefreshTokenRequest request) {
        return Result.success(authService.refreshToken(request.getRefreshToken()));
    }
    
    @Operation(summary = "用户登出")
    @PostMapping("/logout")
    public Result<?> logout(@RequestHeader("X-User-Id") Long userId) {
        authService.logout(userId);
        return Result.success();
    }
    
    @Data
    static class RegisterRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        
        @NotBlank(message = "密码不能为空")
        private String password;
        
        private String nickname;
    }
    
    @Data
    static class LoginRequest {
        @NotBlank(message = "用户名不能为空")
        private String username;
        
        @NotBlank(message = "密码不能为空")
        private String password;

        // 可选：USER / ADMIN，默认 USER
        private String loginType;
    }
    
    @Data
    static class RefreshTokenRequest {
        @NotBlank(message = "刷新令牌不能为空")
        private String refreshToken;
    }
}











