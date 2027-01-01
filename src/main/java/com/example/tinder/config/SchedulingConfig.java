package com.example.tinder.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

/**
 * Scheduler riêng cho các job @Scheduled (dọn token, kiểm tra phiên WebSocket).
 * Không có bean này thì Spring dùng chung scheduler của WebSocket (gửi heartbeat),
 * job truy vấn DB chậm có thể làm trễ heartbeat.
 */
@Configuration
public class SchedulingConfig {

    @Bean(name = "taskScheduler")
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(2);
        scheduler.setThreadNamePrefix("app-scheduler-");
        return scheduler;
    }
}
