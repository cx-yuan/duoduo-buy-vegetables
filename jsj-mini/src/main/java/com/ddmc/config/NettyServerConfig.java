package com.ddmc.config;

import com.ddmc.netty.ImWebSocketServer;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Netty 服务生命周期管理
 * Spring Boot 启动完成后，在独立线程中启动 Netty WebSocket 服务
 */
@Slf4j
@Component
public class NettyServerConfig implements CommandLineRunner {

    @Autowired
    private ImWebSocketServer imWebSocketServer;

    @Override
    public void run(String... args) {
        Thread nettyThread = new Thread(() -> imWebSocketServer.start(), "netty-ws-server");
        nettyThread.setDaemon(true);
        nettyThread.start();
        log.info("Netty WebSocket 服务线程已启动");
    }

    @PreDestroy
    public void destroy() {
        log.info("Spring 容器关闭，停止 Netty 服务...");
        imWebSocketServer.shutdown();
    }
}
