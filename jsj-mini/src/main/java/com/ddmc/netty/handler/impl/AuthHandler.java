package com.ddmc.netty.handler.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ddmc.common.cachekey.user.TokenCacheKey;
import com.ddmc.netty.handler.IImHandler;
import com.ddmc.netty.handler.WebSocketFrameHandler;
import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.netty.session.ImSessionManager;
import com.ddmc.util.MiniRedisUtil;
import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 鉴权 Handler — 客户端发送 token，服务端校验后建立会话
 */
@Slf4j
@Component
public class AuthHandler implements IImHandler {

    @Autowired
    private ImSessionManager sessionManager;

    @Autowired
    private MiniRedisUtil miniRedisUtil;

    @Override
    public MsgType supportType() {
        return MsgType.AUTH;
    }

    @Override
    public void handle(ChannelHandlerContext ctx, ImPacket packet) {
        JSONObject body = ChatHandler.parseBody(packet.getBody(), JSONObject.class);
        String token = body != null ? body.getString("token") : null;

        if (token == null || token.isBlank()) {
            sendAuthResp(ctx, packet, false, "token不能为空");
            ctx.close();
            return;
        }

        // 复用现有 token 校验：从 Redis 取 userId
        TokenCacheKey cacheKey = new TokenCacheKey(token);
        Object userIdObj = miniRedisUtil.get(cacheKey);

        if (userIdObj == null) {
            sendAuthResp(ctx, packet, false, "token无效或已过期");
            ctx.close();
            return;
        }

        Long userId = Long.valueOf(userIdObj.toString());

        // 设置 Channel 属性
        ImChannelAttrKeys.setUserId(ctx.channel(), userId);
        ImChannelAttrKeys.setAuthenticated(ctx.channel(), true);
        ImChannelAttrKeys.setLastHeartbeat(ctx.channel(), System.currentTimeMillis());

        // 注册到会话管理器
        sessionManager.addSession(userId, ctx.channel());

        sendAuthResp(ctx, packet, true, null);
        log.info("用户 {} 鉴权成功", userId);
    }

    private void sendAuthResp(ChannelHandlerContext ctx, ImPacket request, boolean success, String error) {
        ImPacket resp = new ImPacket();
        resp.setMsgType(MsgType.AUTH_RESP.getCode());
        resp.setRequestId(request.getRequestId());
        resp.setTimestamp(System.currentTimeMillis());

        if (success) {
            Long userId = ImChannelAttrKeys.getUserId(ctx.channel());
            resp.setBody(Map.of("success", true, "userId", userId));
        } else {
            resp.setBody(Map.of("success", false, "error", error));
        }

        WebSocketFrameHandler.sendPacket(ctx, resp);
    }
}
