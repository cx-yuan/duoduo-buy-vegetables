package com.ddmc.netty;

import com.ddmc.config.NettyWebSocketProperties;
import com.ddmc.netty.handler.OriginCheckHandler;
import com.ddmc.netty.handler.WebSocketFrameHandler;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.timeout.IdleStateHandler;
import io.netty.util.concurrent.DefaultEventExecutorGroup;
import io.netty.util.concurrent.EventExecutorGroup;
import io.netty.util.concurrent.RejectedExecutionHandlers;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Netty WebSocket 服务器
 */
@Slf4j
@Component
public class ImWebSocketServer {

    @Autowired
    private NettyWebSocketProperties properties;

    @Autowired
    private WebSocketFrameHandler webSocketFrameHandler;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    /** 业务线程池 — 数据库等阻塞 I/O 在此执行，不占用 Netty EventLoop */
    private EventExecutorGroup businessGroup;

    public void start() {
        bossGroup = new NioEventLoopGroup(properties.getBossThreads());
        workerGroup = new NioEventLoopGroup(properties.getWorkerThreads());
        businessGroup = createBusinessGroup(
                properties.getBusinessThreads(),
                properties.getBusinessQueueCapacity());

        try {
            ServerBootstrap bootstrap = new ServerBootstrap();
            bootstrap.group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel ch) {
                            ChannelPipeline pipeline = ch.pipeline();
                            pipeline.addLast(new HttpServerCodec());
                            pipeline.addLast(new HttpObjectAggregator(properties.getMaxFrameSize()));
                            // Origin 校验 — 放在 HTTP 聚合之后、WS 握手之前
                            pipeline.addLast(new OriginCheckHandler(properties.getAllowedOrigins()));
                            pipeline.addLast(new IdleStateHandler(
                                    properties.getReaderIdleSeconds(), 0, 0, TimeUnit.SECONDS));
                            pipeline.addLast(new WebSocketServerProtocolHandler(
                                    properties.getWebsocketPath(), null, true, properties.getMaxFrameSize()));
                            // 业务 Handler 使用独立线程池，避免阻塞 EventLoop
                            pipeline.addLast(businessGroup, webSocketFrameHandler);
                        }
                    });

            ChannelFuture future = bootstrap.bind(properties.getPort()).sync();
            log.info("IM WebSocket 服务启动成功，端口: {}, 路径: {}, 允许Origin: {}",
                    properties.getPort(), properties.getWebsocketPath(),
                    properties.getAllowedOrigins().isEmpty() ? "[不校验]" : properties.getAllowedOrigins());
            future.channel().closeFuture().sync();
        } catch (InterruptedException e) {
            log.error("IM WebSocket 服务被中断", e);
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("IM WebSocket 服务启动失败", e);
        } finally {
            shutdown();
        }
    }

    /**
     * 创建有界业务线程池，任务溢出直接抛出 RejectedExecutionException，
     * 由调用方（WebSocketFrameHandler）关闭 channel，防止 OOM。
     */
    private EventExecutorGroup createBusinessGroup(int threads, int queueCapacity) {
        final AtomicInteger idx = new AtomicInteger();
        ThreadFactory factory = r -> {
            Thread t = new Thread(r, "im-business-" + idx.incrementAndGet());
            t.setDaemon(false);
            return t;
        };
        return new DefaultEventExecutorGroup(
                threads,
                factory,
                queueCapacity,
                RejectedExecutionHandlers.reject());
    }

    public void shutdown() {
        if (businessGroup != null) {
            businessGroup.shutdownGracefully();
        }
        if (bossGroup != null) {
            bossGroup.shutdownGracefully();
        }
        if (workerGroup != null) {
            workerGroup.shutdownGracefully();
        }
        log.info("IM WebSocket 服务已关闭");
    }
}
