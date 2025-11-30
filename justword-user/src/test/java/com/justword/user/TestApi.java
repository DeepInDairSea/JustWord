package com.justword.user;

import com.justword.user.schedule.UserStatisticsScheduleTask;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class TestApi {
    @Autowired
    private UserStatisticsScheduleTask userStatisticsScheduleTask;

    @Test
    void testSchedule() {
        userStatisticsScheduleTask.refreshActiveUserStatistics();
    }
}
