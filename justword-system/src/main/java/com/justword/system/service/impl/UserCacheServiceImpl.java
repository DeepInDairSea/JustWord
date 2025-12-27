package com.justword.system.service.impl;

import com.justword.common.dto.UserDTO;
import com.justword.system.entity.User;
import com.justword.system.mapper.UserMapper;
import com.justword.system.service.UserCacheService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class UserCacheServiceImpl implements UserCacheService {

    private static final String USER_CACHE_KEY = "user:search:all";
    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public List<UserDTO> loadUsersToCache() {
        List<User> users = userMapper.selectList(null);
        List<UserDTO> dtoList = users.stream().map(this::convertToDTO).collect(Collectors.toList());
        ValueOperations<String, Object> ops = redisTemplate.opsForValue();
        ops.set(USER_CACHE_KEY, dtoList);
        return dtoList;
    }

    private UserDTO convertToDTO(User user) {
        if (user == null) return null;
        UserDTO dto = new UserDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }
}










