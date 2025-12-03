package com.justword.user.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置
 */
@Configuration
public class RedisConfig {

    /**
     * 推荐：使用自定义 ObjectMapper，并交给 GenericJackson2JsonRedisSerializer 构造函数。
     * 说明：
     * - 避免使用已弃用的 setObjectMapper / enableDefaultTyping 等 API
     * - 正确支持 Java 8 时间类型与类型信息（_type）
     */
    private ObjectMapper redisObjectMapper() {
        ObjectMapper om = new ObjectMapper();
        // 时间模块
        om.registerModule(new JavaTimeModule());
        // 可见性与类型信息（替代已弃用的 enableDefaultTyping）
        om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
        om.activateDefaultTyping(
            LaissezFaireSubTypeValidator.instance,
            ObjectMapper.DefaultTyping.NON_FINAL,
            JsonTypeInfo.As.PROPERTY
        );
        return om;
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // key 采用 String 序列化
        StringRedisSerializer keySerializer = new StringRedisSerializer();
        // value 采用 GenericJackson2JsonRedisSerializer，并传入自定义 ObjectMapper
        GenericJackson2JsonRedisSerializer valueSerializer = new GenericJackson2JsonRedisSerializer(redisObjectMapper());

        template.setKeySerializer(keySerializer);
        template.setHashKeySerializer(keySerializer);
        template.setValueSerializer(valueSerializer);
        template.setHashValueSerializer(valueSerializer);

        template.afterPropertiesSet();
        return template;
    }

    /*
     * 旧实现（已弃用的写法）——仅保留为注释，避免再次误用：
     *
     * // 使用 Jackson2JsonRedisSerializer 并手动 setObjectMapper（3.0 起已弃用）
     * // Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer = new Jackson2JsonRedisSerializer<>(Object.class);
     * // ObjectMapper om = new ObjectMapper();
     * // om.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);
     * // om.enableDefaultTyping(ObjectMapper.DefaultTyping.NON_FINAL); // 已弃用
     * // om.registerModule(new JavaTimeModule());
     * // jackson2JsonRedisSerializer.setObjectMapper(om); // 已弃用且标记移除
     *
     * // 正确做法：
     * // 使用 GenericJackson2JsonRedisSerializer(redisObjectMapper()) 即可
     */
}
