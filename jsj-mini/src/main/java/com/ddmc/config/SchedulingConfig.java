package com.ddmc.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 定时任务开关：用于定期清理登录态失效的 WebSocket 连接（ImSessionGuard）
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
