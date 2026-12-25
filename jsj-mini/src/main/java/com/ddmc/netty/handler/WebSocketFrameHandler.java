package com.ddmc.netty.handler;

import com.alibaba.fastjson2.JSON;
import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.netty.session.ImSessionManager;
import io.netty.channel.ChannelHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import io.netty.handler.timeout.IdleStateEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * WebSocket 帧处理器 — 接收 TextWebSocketFrame，解析为 ImPacket 并分发
 */
@Slf4j
@Component
@ChannelHandler.Sharable
public class WebSocketFrameHandler extends SimpleChannelInboundHandler<TextWebSocketFrame> {

    @Autowired
    private ImHandlerFactory handlerFactory;

    @Autowired
    private ImSessionManager sessionManager;

    @Override
    protected void channelRead0(ChannelHandlerContext ctx, TextWebSocketFrame frame) {
        ImPacket packet;
        try {
            packet = JSON.parseObject(frame.text(), ImPacket.class);
        } catch (Exception e) {
            log.warn("消息格式错误: {}", StringUtils.abbreviate(frame.text(), 200));
            sendError(ctx, "消息格式错误");
            return;
        }

        // 防止 msgType 为 null 导致拆箱 NPE
        if (packet.getMsgType() == null) {
            sendError(ctx, "消息类型不能为空");
            return;
        }

        MsgType msgType = MsgType.of(packet.getMsgType());
        if (msgType == null) {
            sendError(ctx, "未知消息类型: " + packet.getMsgType());
            return;
        }

        // 未鉴权时只允许 AUTH
        if (!ImChannelAttrKeys.isAuthenticated(ctx.channel()) && msgType != MsgType.AUTH) {
            sendError(ctx, "请先完成鉴权");
            ctx.close();
            return;
        }

        IImHandler handler = handlerFactory.getHandler(msgType);
        if (handler == null) {
            sendError(ctx, "不支持的消息类型: " + msgType);
            return;
        }

        try {
            handler.handle(ctx, packet);
        } catch (Exception e) {
            log.error("处理消息异常, msgType={}", msgType, e);
            sendError(ctx, "服务器内部错误");
        }
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
        if (evt instanceof IdleStateEvent) {
            log.info("连接空闲超时，关闭: {}", ctx.channel().remoteAddress());
            ctx.close();
        } else {
            super.userEventTriggered(ctx, evt);
        }
    }

    @Override
    public void channelInactive(ChannelHandlerContext ctx) throws Exception {
        Long userId = ImChannelAttrKeys.getUserId(ctx.channel());
        if (userId != null) {
            sessionManager.removeSession(userId, ctx.channel());
        }
        super.channelInactive(ctx);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("WebSocket 异常: {}", ctx.channel().remoteAddress(), cause);
        ctx.close();
    }

    /**
     * 发送错误响应
     */
    private void sendError(ChannelHandlerContext ctx, String message) {
        Map<String, Object> resp = new HashMap<>();
        resp.put("msgType", MsgType.SYSTEM.getCode());
        resp.put("body", Map.of("error", message));
        ctx.writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(resp)));
    }

    /**
     * 工具方法：向指定 Channel 发送 ImPacket
     */
    public static void sendPacket(ChannelHandlerContext ctx, ImPacket packet) {
        ctx.writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(packet)));
    }
}
