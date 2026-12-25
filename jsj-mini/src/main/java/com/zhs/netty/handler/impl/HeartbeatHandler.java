package com.zhs.netty.handler.impl;

import com.zhs.netty.handler.IImHandler;
import com.zhs.netty.handler.WebSocketFrameHandler;
import com.zhs.netty.protocol.ImPacket;
import com.zhs.netty.protocol.MsgType;
import com.zhs.netty.session.ImChannelAttrKeys;
import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 心跳 Handler — 收到心跳后回复 pong，更新最后活跃时间
 */
@Slf4j
@Component
public class HeartbeatHandler implements IImHandler {

    @Override
    public MsgType supportType() {
        return MsgType.HEARTBEAT;
    }

    @Override
    public void handle(ChannelHandlerContext ctx, ImPacket packet) {
        ImChannelAttrKeys.setLastHeartbeat(ctx.channel(), System.currentTimeMillis());

        // 回复心跳
        ImPacket pong = new ImPacket();
        pong.setMsgType(MsgType.HEARTBEAT.getCode());
        pong.setTimestamp(System.currentTimeMillis());
        WebSocketFrameHandler.sendPacket(ctx, pong);
    }
}
