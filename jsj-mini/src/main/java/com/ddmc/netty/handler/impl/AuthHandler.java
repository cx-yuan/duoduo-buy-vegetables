package com.ddmc.netty.handler.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ddmc.netty.handler.IImHandler;
import com.ddmc.netty.handler.WebSocketFrameHandler;
import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.netty.session.ImSessionGuard;
import com.ddmc.netty.session.ImSessionManager;
import com.ddmc.service.auth.AuthService;
import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 鉴权 Handler — 客户端发送 token，服务端校验登录会话与账号状态后建立会话
 */
@Slf4j
@Component
public class AuthHandler implements IImHandler {

    @Autowired
    private ImSessionManager sessionManager;

    @Autowired
    private AuthService authService;

    @Autowired
    private ImSessionGuard sessionGuard;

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

        // 已认证连接：重复 AUTH 必须先校验 Token 与账号状态，且不允许切换账号身份
        if (ImChannelAttrKeys.isAuthenticated(ctx.channel())) {
            String existingToken = ImChannelAttrKeys.getToken(ctx.channel());
            Long existingUserId = ImChannelAttrKeys.getUserId(ctx.channel());
            Long activeUserId = authService.resolveActiveUserId(token);
            if (activeUserId == null) {
                // Token 已失效或账号被禁用：不能返回鉴权成功，直接清理并断开连接
                sendAuthResp(ctx, packet, false, "token无效或账号已被禁用");
                sessionGuard.invalidate(ctx.channel());
                return;
            }
            if (existingToken != null && existingToken.equals(token)
                    && existingUserId != null && existingUserId.equals(activeUserId)) {
                // 同一连接、同一有效 Token 重复鉴权：幂等返回成功，不重复注册会话（避免误关当前连接或残留映射）
                ImChannelAttrKeys.setLastHeartbeat(ctx.channel(), System.currentTimeMillis());
                sendAuthResp(ctx, packet, true, null);
                return;
            }
            sendAuthResp(ctx, packet, false, "连接已认证，不能切换账号");
            return;
        }

        // 统一校验：数据库登录会话有效 + 账号未删除且状态正常（不直接信任 Redis 缓存）
        Long userId = authService.resolveActiveUserId(token);
        if (userId == null) {
            sendAuthResp(ctx, packet, false, "token无效或账号已被禁用");
            ctx.close();
            return;
        }

        // 设置 Channel 属性（保存 Token，供后续消息校验账号/会话有效性）
        ImChannelAttrKeys.setUserId(ctx.channel(), userId);
        ImChannelAttrKeys.setAuthenticated(ctx.channel(), true);
        ImChannelAttrKeys.setToken(ctx.channel(), token);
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
