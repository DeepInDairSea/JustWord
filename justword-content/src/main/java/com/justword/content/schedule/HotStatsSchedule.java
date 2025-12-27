package com.justword.content.schedule;

import com.justword.content.service.IContentDailyStatsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 热点统计定时任务
 * 定期清理超出限制的数据，标记为逻辑删除
 */
@Slf4j
@Component
public class HotStatsSchedule {
    
    @Autowired
    private IContentDailyStatsService contentDailyStatsService;
    
    /**
     * 每天凌晨2点执行，逻辑删除超出100条的热点数据
     * 保留数据用于年度热点报告
     */
    @Scheduled(cron = "0 0 2 * * ?")
    public void markExcessAsDeleted() {
        log.info("开始执行热点数据清理任务...");
        try {
            contentDailyStatsService.markExcessAsDeleted();
            log.info("热点数据清理任务完成");
        } catch (Exception e) {
            log.error("热点数据清理任务失败", e);
        }
    }
}








