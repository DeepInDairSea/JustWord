package com.justword.user.schedule;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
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
     * 每天凌晨 2 点执行一次，刷新所有用户的统计数据（分批处理优化）
     * cron 表达式：秒 分 时 日 月 周
     * 0 0 2 * * ? 表示每天凌晨 2 点执行
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void refreshAllUserStatistics() {
        log.info("开始执行定时任务：刷新所有用户的统计数据（分批处理）");
        
        try {
            // 分批处理，每批处理 200 个用户
            final int BATCH_SIZE = 200;
            int page = 1;
            int totalProcessed = 0;
            int totalSuccess = 0;
            int totalFail = 0;
            
            while (true) {
                // 分页查询用户
                com.baomidou.mybatisplus.extension.plugins.pagination.Page<User> userPage = 
                    new com.baomidou.mybatisplus.extension.plugins.pagination.Page<>(page, BATCH_SIZE);
                com.baomidou.mybatisplus.core.metadata.IPage<User> pageResult = userMapper.selectPage(userPage, null);
                
                List<User> batchUsers = pageResult.getRecords();
                
                if (batchUsers == null || batchUsers.isEmpty()) {
                    break; // 没有更多用户了
                }
                
                log.info("处理第 {} 批用户，共 {} 个用户", page, batchUsers.size());
                
                // 处理当前批次
                for (User user : batchUsers) {
                    try {
                        userStatisticsService.refreshUserStatistics(user.getId());
                        totalSuccess++;
                    } catch (Exception e) {
                        totalFail++;
                        log.error("刷新用户统计数据失败，userId={}, error={}", user.getId(), e.getMessage());
                    }
                }
                
                totalProcessed += batchUsers.size();
                
                // 如果当前页数据少于批次大小，说明已经是最后一页
                if (batchUsers.size() < BATCH_SIZE) {
                    break;
                }
                
                // 延迟 100ms，避免数据库压力过大
                try {
                    Thread.sleep(100);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    log.warn("定时任务被中断");
                    break;
                }
                
                page++;
            }
            
            log.info("定时任务执行完成：总处理={}, 成功={}, 失败={}", totalProcessed, totalSuccess, totalFail);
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

