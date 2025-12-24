package com.justword.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类
 */
@Slf4j
public class JwtUtil {
    
    private static final String SECRET = "justword-secret-key-for-jwt-token-generation-please-change-in-production";
    private static final long ACCESS_TOKEN_EXPIRE = 2 * 60 * 60 * 1000L; // 2小时
    private static final long REFRESH_TOKEN_EXPIRE = 7 * 24 * 60 * 60 * 1000L; // 7天
    
    private static SecretKey getSecretKey() {
        return Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    }
    
    /**
     * 生成访问令牌
     */
    public static String generateAccessToken(Long userId, String username) {
        return generateToken(userId, username, null, ACCESS_TOKEN_EXPIRE);
    }

    public static String generateAccessToken(Long userId, String username, String loginType) {
        return generateToken(userId, username, loginType, ACCESS_TOKEN_EXPIRE);
    }
    
    /**
     * 生成刷新令牌
     */
    public static String generateRefreshToken(Long userId, String username) {
        return generateToken(userId, username, null, REFRESH_TOKEN_EXPIRE);
    }

    public static String generateRefreshToken(Long userId, String username, String loginType) {
        return generateToken(userId, username, loginType, REFRESH_TOKEN_EXPIRE);
    }
    
    /**
     * 生成令牌
     */
    private static String generateToken(Long userId, String username, String loginType, long expire) {
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + expire);
        
        var builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(expireDate);

        if (loginType != null) {
            builder.claim("loginType", loginType);
        }

        return builder.signWith(getSecretKey()).compact();
    }
    
    /**
     * 解析令牌
     */
    public static Claims parseToken(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(getSecretKey())
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (Exception e) {
            log.error("解析 Token 失败: {}", e.getMessage());
            return null;
        }
    }
    
    /**
     * 获取用户ID
     */
    public static Long getUserId(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        return Long.parseLong(claims.getSubject());
    }
    
    /**
     * 获取用户名
     */
    public static String getUsername(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        return claims.get("username", String.class);
    }

    public static String getLoginType(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return null;
        }
        return claims.get("loginType", String.class);
    }
    
    /**
     * 验证令牌是否过期
     */
    public static boolean isTokenExpired(String token) {
        Claims claims = parseToken(token);
        if (claims == null) {
            return true;
        }
        return claims.getExpiration().before(new Date());
    }
}











