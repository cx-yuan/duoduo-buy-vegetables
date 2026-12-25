package com.ddmc.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * Netty WebSocket 配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "im.netty")
public class NettyWebSocketProperties {

    /** WebSocket 端口 */
    private int port = 9001;

    /** Boss 线程数 */
    private int bossThreads = 1;

    /** Worker 线程数 */
    private int workerThreads = 4;

    /** 业务线程池线程数（处理 DB / Redis 等阻塞 I/O） */
    private int businessThreads = 16;

    /** 业务线程池每线程最大任务队列长度（满后拒绝，避免 OOM） */
    private int businessQueueCapacity = 2000;

    /** WebSocket 路径 */
    private String websocketPath = "/ws";

    /** 读空闲超时（秒），超过此时间未收到消息则断开 */
    private int readerIdleSeconds = 90;

    /** 单帧最大字节数（建议 32K 文本） */
    private int maxFrameSize = 65536;

    /**
     * 允许的 Origin 列表（用于 WebSocket 跨站劫持防护）
     * - 空列表 / 单个 "*" 表示不校验（仅建议内网联调使用）
     * - 生产务必配置具体域名，例如：https://admin.example.com
     */
    private List<String> allowedOrigins = Collections.emptyList();
}
