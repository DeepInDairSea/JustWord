package com.justword.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * 限流过滤器（基于 Redis）
 */
@Slf4j
@Component
public class RateLimitFilter implements GlobalFilter, Ordered {
    
    private final ReactiveRedisTemplate<String, String> redisTemplate;
    
    private final RedisScript<Long> rateLimitScript;
    
    // 限流配置：每1分钟 60 次请求（包含登录注册等所有请求）
    // 如果超过限制，返回"请求过于频繁，请稍后再试"
//    private static final int RATE_LIMIT = 60; // 每分钟最多60次请求
    private static final int RATE_LIMIT = 100; // 调试时使用，每10秒钟最多100次请求
//    private static final int WINDOW_SECONDS = 10; // 1分钟时间窗口
    private static final int WINDOW_SECONDS = 10; //调试时使用 10秒时间窗口
    private static final String RATE_LIMIT_KEY_PREFIX = "rate_limit:";
    
    public RateLimitFilter(ReactiveRedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
        // Lua 脚本：滑动窗口限流
        String script = "local key = KEYS[1]\n" +
                "local limit = tonumber(ARGV[1])\n" +
                "local window = tonumber(ARGV[2])\n" +
                "local current = redis.call('INCR', key)\n" +
                "if current == 1 then\n" +
                "    redis.call('EXPIRE', key, window)\n" +
                "end\n" +
                "if current > limit then\n" +
                "    return 0\n" +
                "else\n" +
                "    return 1\n" +
                "end";
        DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
        redisScript.setScriptText(script);
        redisScript.setResultType(Long.class);
        this.rateLimitScript = redisScript;
    }
    
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String clientIp = getClientIp(exchange);
        String key = RATE_LIMIT_KEY_PREFIX + clientIp;
        
        List<String> keys = Collections.singletonList(key);
        List<String> args = List.of(String.valueOf(RATE_LIMIT), String.valueOf(WINDOW_SECONDS));
        
        return redisTemplate.execute(rateLimitScript, keys, args)
                .next()  // 将 Flux 转换为 Mono，取第一个结果
                .flatMap(result -> {
                    if (result != null && result == 1) {
                        return chain.filter(exchange);
                    } else {
                        log.warn("IP {} 触发限流", clientIp);
                        return tooManyRequests(exchange.getResponse());
                    }
                })
                .onErrorResume(e -> {
                    log.error("限流检查异常", e);
                    return chain.filter(exchange);
                });
    }
    
    /**
     * 获取客户端 IP
     */
    private String getClientIp(ServerWebExchange exchange) {
        String xForwardedFor = exchange.getRequest().getHeaders().getFirst("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return exchange.getRequest().getRemoteAddress() != null 
                ? exchange.getRequest().getRemoteAddress().getAddress().getHostAddress() 
                : "unknown";
    }
    
    /**
     * 返回限流响应
     */
    private Mono<Void> tooManyRequests(ServerHttpResponse response) {
        response.setStatusCode(HttpStatus.TOO_MANY_REQUESTS);
        response.getHeaders().add("Content-Type", "application/json;charset=UTF-8");
        String body = "{\"code\":429,\"message\":\"请求过于频繁，请稍后再试\",\"data\":null}";
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }
    
    @Override
    public int getOrder() {
        return -200;
    }
}

