package com.justword.user.service;

import com.justword.user.entity.vo.UserStatisticsVO;

import java.util.List;
import java.util.Map;

/**
 * 用户统计数据服务接口
 */
public interface IUserStatisticsService {
    
    /**
     * 获取用户统计数据
     * @param userId 用户ID
     * @return 统计数据
     */
    UserStatisticsVO getUserStatistics(Long userId);
    
    /**
     * 刷新用户统计数据（重新计算）
     * @param userId 用户ID
     * @return 统计数据
     */
    UserStatisticsVO refreshUserStatistics(Long userId);
    
    /**
     * 批量获取用户统计数据
     * @param userIds 用户ID列表
     * @return 用户ID到统计数据的映射
     */
    Map<Long, UserStatisticsVO> batchGetUserStatistics(List<Long> userIds);
}

