package com.ddmc.netty.handler.impl;

import com.alibaba.fastjson2.JSON;
import com.ddmc.netty.handler.IImHandler;
import com.ddmc.netty.handler.WebSocketFrameHandler;
import com.ddmc.netty.protocol.GroupChatBody;
import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.netty.session.ImSessionGuard;
import com.ddmc.netty.session.ImSessionManager;
import com.ddmc.service.dto.im.GroupChatCommand;
import com.ddmc.service.im.ImChatService;
import com.ddmc.service.im.ImGroupService;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.http.websocketx.TextWebSocketFrame;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 群聊消息 Handler
 *
 * 流程：校验成员身份 -> 持久化 -> 遍历群成员推送
 */
@Slf4j
@Component
public class GroupChatHandler implements IImHandler {

    @Autowired
    private ImSessionManager sessionManager;

    @Autowired
    private ImChatService imChatService;

    @Autowired
    private ImGroupService imGroupService;

    @Autowired
    private ImSessionGuard sessionGuard;

    @Override
    public MsgType supportType() {
        return MsgType.GROUP_CHAT;
    }

    @Override
    public void handle(ChannelHandlerContext ctx, ImPacket packet) {
        Long senderId = ImChannelAttrKeys.getUserId(ctx.channel());
        if (senderId == null) {
            log.warn("发送者 userId 为空，跳过处理");
            return;
        }

        GroupChatBody body = ChatHandler.parseBody(packet.getBody(), GroupChatBody.class);
        if (body == null || body.getGroupId() == null) {
            return;
        }

        // 校验发送者是否为群成员
        if (!imGroupService.isMember(body.getGroupId(), senderId)) {
            log.warn("用户 {} 不是群 {} 的成员", senderId, body.getGroupId());
            return;
        }

        // 持久化消息（内部已更新所有群成员的会话记录）
        Long msgId = imChatService.sendGroupMessage(senderId, toGroupChatCommand(body));

        // ACK 回发送方
        ImPacket ack = new ImPacket();
        ack.setMsgType(MsgType.ACK.getCode());
        ack.setRequestId(packet.getRequestId());
        ack.setTimestamp(System.currentTimeMillis());
        ack.setBody(Map.of("msgId", msgId, "clientMsgId", body.getClientMsgId() != null ? body.getClientMsgId() : ""));
        WebSocketFrameHandler.sendPacket(ctx, ack);

        // 推送给群内其他在线成员
        List<Long> memberIds = imGroupService.getMemberUserIds(body.getGroupId());
        ImPacket push = new ImPacket();
        push.setMsgType(MsgType.MSG_PUSH.getCode());
        push.setTimestamp(System.currentTimeMillis());
        push.setBody(Map.of(
                "msgId", msgId,
                "senderId", senderId,
                "groupId", body.getGroupId(),
                "msgType", body.getMsgType() != null ? body.getMsgType() : 1,
                "content", body.getContent() != null ? body.getContent() : "",
                "extra", body.getExtra() != null ? body.getExtra() : "",
                "conversationType", 2
        ));
        String pushJson = JSON.toJSONString(push);

        for (Long memberId : memberIds) {
            if (memberId.equals(senderId)) {
                continue;
            }
            Channel memberChannel = sessionManager.getChannel(memberId);
            if (memberChannel != null && memberChannel.isActive()) {
                // 推送前确认目标会话登录态仍然有效（失效则清理连接并跳过推送）
                if (!sessionGuard.isSessionValid(memberChannel)) {
                    sessionGuard.invalidate(memberChannel);
                    continue;
                }
                memberChannel.writeAndFlush(new TextWebSocketFrame(pushJson));
            }
        }
    }

    private GroupChatCommand toGroupChatCommand(GroupChatBody body) {
        GroupChatCommand command = new GroupChatCommand();
        command.setGroupId(body.getGroupId());
        command.setMsgType(body.getMsgType());
        command.setContent(body.getContent());
        command.setClientMsgId(body.getClientMsgId());
        command.setExtra(body.getExtra());
        return command;
    }
}
