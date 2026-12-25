package com.ddmc.netty.handler.impl;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.ddmc.netty.handler.IImHandler;
import com.ddmc.netty.handler.WebSocketFrameHandler;
import com.ddmc.netty.protocol.ChatBody;
import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.netty.session.ImSessionGuard;
import com.ddmc.netty.session.ImSessionManager;
import com.ddmc.service.dto.im.SingleChatCommand;
import com.ddmc.service.im.ImChatService;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 单聊消息 Handler
 *
 * 流程：验证 -> 持久化 -> 投递/离线存储 -> ACK
 */
@Slf4j
@Component
public class ChatHandler implements IImHandler {

    @Autowired
    private ImSessionManager sessionManager;

    @Autowired
    private ImChatService imChatService;

    @Autowired
    private ImSessionGuard sessionGuard;

    @Override
    public MsgType supportType() {
        return MsgType.CHAT;
    }

    @Override
    public void handle(ChannelHandlerContext ctx, ImPacket packet) {
        Long senderId = ImChannelAttrKeys.getUserId(ctx.channel());
        if (senderId == null) {
            log.warn("发送者 userId 为空，跳过处理");
            return;
        }

        ChatBody chatBody = parseBody(packet.getBody(), ChatBody.class);
        if (chatBody == null || chatBody.getReceiverId() == null) {
            return;
        }

        // 不允许自己给自己发消息
        if (senderId.equals(chatBody.getReceiverId())) {
            WebSocketFrameHandler.sendPacket(ctx, buildSystemPacket(packet, "不能给自己发消息"));
            return;
        }

        // 持久化消息 + 更新会话
        Long msgId = imChatService.sendMessage(senderId, toSingleChatCommand(chatBody));

        // ACK 回发送方（告知消息已入库，返回服务端 msgId）
        ImPacket ack = new ImPacket();
        ack.setMsgType(MsgType.ACK.getCode());
        ack.setRequestId(packet.getRequestId());
        ack.setTimestamp(System.currentTimeMillis());
        ack.setBody(Map.of("msgId", msgId, "clientMsgId", chatBody.getClientMsgId() != null ? chatBody.getClientMsgId() : ""));
        WebSocketFrameHandler.sendPacket(ctx, ack);

        // 推送给接收方（如果在线且登录态仍有效）
        Channel receiverChannel = sessionManager.getChannel(chatBody.getReceiverId());
        if (receiverChannel != null && receiverChannel.isActive()) {
            if (!sessionGuard.isSessionValid(receiverChannel)) {
                // 目标会话登录态已失效（账号被禁用/Token撤销/会话过期）：清理连接，不再推送
                sessionGuard.invalidate(receiverChannel);
                return;
            }
            ImPacket push = new ImPacket();
            push.setMsgType(MsgType.MSG_PUSH.getCode());
            push.setTimestamp(System.currentTimeMillis());
            push.setBody(Map.of(
                    "msgId", msgId,
                    "senderId", senderId,
                    "msgType", chatBody.getMsgType() != null ? chatBody.getMsgType() : 1,
                    "content", chatBody.getContent() != null ? chatBody.getContent() : "",
                    "extra", chatBody.getExtra() != null ? chatBody.getExtra() : "",
                    "conversationType", 1
            ));
            // 在写入成功后才标记已送达
            receiverChannel.writeAndFlush(new TextWebSocketFrame(JSON.toJSONString(push)))
                    .addListener(f -> {
                        if (f.isSuccess()) {
                            imChatService.updateMessageStatus(msgId, 1, null);
                        }
                    });
        }
    }

    /**
     * 安全解析 body，兼容 JSONObject / Map / 其他类型
     */
    static <T> T parseBody(Object body, Class<T> clazz) {
        if (body == null) {
            return null;
        }
        try {
            if (body instanceof JSONObject jsonObj) {
                return jsonObj.toJavaObject(clazz);
            }
            return JSON.parseObject(JSON.toJSONString(body), clazz);
        } catch (Exception e) {
            log.warn("body 解析失败: {}", e.getMessage());
            return null;
        }
    }

    static ImPacket buildSystemPacket(ImPacket request, String error) {
        ImPacket resp = new ImPacket();
        resp.setMsgType(MsgType.SYSTEM.getCode());
        resp.setRequestId(request.getRequestId());
        resp.setTimestamp(System.currentTimeMillis());
        resp.setBody(Map.of("error", error));
        return resp;
    }

    private SingleChatCommand toSingleChatCommand(ChatBody chatBody) {
        SingleChatCommand command = new SingleChatCommand();
        command.setReceiverId(chatBody.getReceiverId());
        command.setMsgType(chatBody.getMsgType());
        command.setContent(chatBody.getContent());
        command.setClientMsgId(chatBody.getClientMsgId());
        command.setExtra(chatBody.getExtra());
        return command;
    }
}
