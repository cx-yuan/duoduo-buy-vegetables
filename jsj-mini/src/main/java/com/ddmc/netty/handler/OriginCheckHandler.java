package com.ddmc.netty.handler;

import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.DefaultFullHttpResponse;
import io.netty.handler.codec.http.FullHttpRequest;
import io.netty.handler.codec.http.FullHttpResponse;
import io.netty.handler.codec.http.HttpHeaderNames;
import io.netty.handler.codec.http.HttpResponseStatus;
import io.netty.handler.codec.http.HttpVersion;
import io.netty.util.ReferenceCountUtil;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * WebSocket 握手前 Origin 校验 — 防跨站 WebSocket 劫持 (CSWSH)
 * 放在 HttpObjectAggregator 之后、WebSocketServerProtocolHandler 之前。
 */
@Slf4j
@ChannelHandler.Sharable
public class OriginCheckHandler extends SimpleChannelInboundHandler<FullHttpRequest> {

    private final List<String> allowedOrigins;
    private final boolean passThrough;

    public OriginCheckHandler(List<String> allowedOrigins) {
        super(false);
        this.allowedOrigins = allowedOrigins;
        this.passThrough = allowedOrigins == null
                || allowedOrigins.isEmpty()
                || allowedOrigins.contains("*");
    }

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, FullHttpRequest req) {
        if (passThrough) {
            ctx.fireChannelRead(req);
            return;
        }

        String origin = req.headers().get(HttpHeaderNames.ORIGIN);
        if (origin == null || !allowedOrigins.contains(origin)) {
            log.warn("拒绝非法 Origin 的 WebSocket 握手: origin={}, uri={}, remote={}",
                    origin, req.uri(), ctx.channel().remoteAddress());
            FullHttpResponse resp = new DefaultFullHttpResponse(
                    HttpVersion.HTTP_1_1, HttpResponseStatus.FORBIDDEN, Unpooled.EMPTY_BUFFER);
            resp.headers().set(HttpHeaderNames.CONTENT_LENGTH, 0);
            ctx.writeAndFlush(resp).addListener(ChannelFutureListener.CLOSE);
            ReferenceCountUtil.release(req);
            return;
        }
        ctx.fireChannelRead(req);
    }
}
