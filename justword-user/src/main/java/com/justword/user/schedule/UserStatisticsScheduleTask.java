package com.justword.user.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.justword.user.entity.User;
import com.justword.user.mapper.UserMapper;
import com.justword.user.service.IUserStatisticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户统计数据定时任务
 * 定期刷新所有用户的统计数据
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserStatisticsScheduleTask {
    
    private final UserMapper userMapper;
    private final IUserStatisticsService userStatisticsService;
    
    /**
     * 每天凌晨 2 点执行一次，刷新所有用户的统计数据
     * cron 表达式：秒 分 时 日 月 周
     * 0 0 2 * * ? 表示每天凌晨 2 点执行
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void refreshAllUserStatistics() {
        log.info("开始执行定时任务：刷新所有用户的统计数据");
        
        try {
            // 查询所有用户
            List<User> allUsers = userMapper.selectList(null);
            
            if (allUsers == null || allUsers.isEmpty()) {
                log.info("没有用户需要刷新统计数据");
                return;
            }
            
            int total = allUsers.size();
            int successCount = 0;
            int failCount = 0;
            
            // 遍历所有用户，刷新统计数据
            for (User user : allUsers) {
                try {
                    userStatisticsService.refreshUserStatistics(user.getId());
                    successCount++;
                    log.debug("刷新用户统计数据成功，userId={}", user.getId());
                } catch (Exception e) {
                    failCount++;
                    log.error("刷新用户统计数据失败，userId={}, error={}", user.getId(), e.getMessage());
                }
            }
            
            log.info("定时任务执行完成：总数={}, 成功={}, 失败={}", total, successCount, failCount);
        } catch (Exception e) {
            log.error("定时任务执行异常", e);
        }
    }
    
    /**
     * 每小时执行一次，刷新活跃用户的统计数据
     * 只刷新最近 7 天内有更新的用户
     * cron 表达式：0 0 * * * ? 表示每小时整点执行
     */
    @Scheduled(cron = "0 0 * * * ?")
    public void refreshActiveUserStatistics() {
        log.info("开始执行定时任务：刷新活跃用户的统计数据");
        
        try {
            // 查询最近 7 天内有更新的用户
            // 这里简化处理，实际可以根据业务需求调整查询条件
            LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.ge(User::getUpdateTime, LocalDateTime.now().minusDays(7));
            List<User> activeUsers = userMapper.selectList(queryWrapper);
            
            if (activeUsers == null || activeUsers.isEmpty()) {
                log.info("没有活跃用户需要刷新统计数据");
                return;
            }
            
            int total = activeUsers.size();
            int successCount = 0;
            int failCount = 0;
            
            // 遍历活跃用户，刷新统计数据
            for (User user : activeUsers) {
                try {
                    userStatisticsService.refreshUserStatistics(user.getId());
                    successCount++;
                    log.debug("刷新活跃用户统计数据成功，userId={}", user.getId());
                } catch (Exception e) {
                    failCount++;
                    log.error("刷新活跃用户统计数据失败，userId={}, error={}", user.getId(), e.getMessage());
                }
            }
            
            log.info("活跃用户统计任务执行完成：总数={}, 成功={}, 失败={}", total, successCount, failCount);
        } catch (Exception e) {
            log.error("活跃用户统计任务执行异常", e);
        }
    }
}

