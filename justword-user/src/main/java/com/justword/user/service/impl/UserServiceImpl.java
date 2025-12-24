package com.justword.user.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.justword.common.dto.UserDTO;
import com.justword.user.entity.User;
import com.justword.user.mapper.UserMapper;
import com.justword.user.service.IUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户服务实现
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {

    private static final String USER_CACHE_KEY = "user:search:all";
    private static final int DEFAULT_LIMIT = 10;
    private static final int MAX_LIMIT = 50;
    private final RedisTemplate<String, Object> redisTemplate;
    
    @Override
    public UserDTO getUserById(Long id) {
        User user = this.getById(id);
        return convertToDTO(user);
    }
    
    @Override
    public List<UserDTO> getUsersByIds(List<Long> ids) {
        List<User> users = this.listByIds(ids);
        return users.stream().map(this::convertToDTO).collect(Collectors.toList());
    }
    
    @Override
    public List<UserDTO> searchUsers(String keyword, Integer limit) {
        String trimmed = keyword == null ? "" : keyword.trim();
        int size = normalizeLimit(limit);
        List<UserDTO> cached = getCachedUsers();
        if (cached == null || cached.isEmpty()) {
            cached = loadAllUsersToCache();
        }
        if (cached == null) {
            cached = Collections.emptyList();
        }

        // 无关键词：返回随机推荐
        if (trimmed.isEmpty()) {
            return pickRandom(cached, size);
        }

        String lower = trimmed.toLowerCase(Locale.ROOT);
        return cached.stream()
                .filter(u -> matches(lower, u))
                .limit(size)
                .collect(Collectors.toList());
    }

    @Override
    public List<UserDTO> loadAllUsersToCache() {
        List<User> users = this.list();
        List<UserDTO> dtos = users == null ? Collections.emptyList()
                : users.stream().map(this::convertToDTO).collect(Collectors.toList());
        ValueOperations<String, Object> ops = redisTemplate.opsForValue();
        List<UserDTO> cacheValue = Objects.requireNonNullElse(dtos, Collections.emptyList());
        ops.set(USER_CACHE_KEY, new ArrayList<>(cacheValue));
        return cacheValue;
    }
    
    private UserDTO convertToDTO(User user) {
        if (user == null) return null;
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }
    
    @SuppressWarnings("unchecked")
    private List<UserDTO> getCachedUsers() {
        Object cached = redisTemplate.opsForValue().get(USER_CACHE_KEY);
        if (cached instanceof List<?>) {
            return (List<UserDTO>) cached;
        }
        return null;
    }

    private boolean matches(String lowerKeyword, UserDTO user) {
        if (user == null) return false;
        String username = user.getUsername() == null ? "" : user.getUsername().toLowerCase(Locale.ROOT);
        String nickname = user.getNickname() == null ? "" : user.getNickname().toLowerCase(Locale.ROOT);
        return username.contains(lowerKeyword) || nickname.contains(lowerKeyword);
    }

    private List<UserDTO> pickRandom(List<UserDTO> source, int limit) {
        if (source == null || source.isEmpty()) {
            return Collections.emptyList();
        }
        List<UserDTO> copy = new ArrayList<>(source);
        Collections.shuffle(copy);
        if (copy.size() > limit) {
            return new ArrayList<>(copy.subList(0, limit));
        }
        return copy;
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null || limit <= 0) return DEFAULT_LIMIT;
        return Math.min(limit, MAX_LIMIT);
    }
    
    // 注意：用户相关内容（发布、收藏、点赞）应该直接由前端调用content-service
    // 保持服务解耦：user-service只负责用户信息管理，content-service负责内容相关业务
    
    // ... 其他接口
}
