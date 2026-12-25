package com.ddmc.netty.handler.impl;

import com.alibaba.fastjson2.JSONObject;
import com.ddmc.netty.handler.IImHandler;
import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.service.im.ImChatService;
import io.netty.channel.ChannelHandlerContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 消息确认 Handler
 *
 * 客户端发送 ACK 表示消息已送达或已读
 * body: {"msgId": 123, "ackType": 1}  (1=已送达, 2=已读)
 */
@Slf4j
@Component
public class AckHandler implements IImHandler {

    @Autowired
    private ImChatService imChatService;

    @Override
    public MsgType supportType() {
        return MsgType.ACK;
    }

    @Override
    public void handle(ChannelHandlerContext ctx, ImPacket packet) {
        Long userId = ImChannelAttrKeys.getUserId(ctx.channel());
        if (userId == null) {
            log.warn("用户 userId 为空，跳过处理");
            return;
        }

        JSONObject body = ChatHandler.parseBody(packet.getBody(), JSONObject.class);
        if (body == null) {
            return;
        }

        Long msgId = body.getLong("msgId");
        Integer ackType = body.getInteger("ackType");

        if (msgId == null || ackType == null) {
            return;
        }

        // 更新消息状态（带权限校验）
        imChatService.updateMessageStatus(msgId, ackType, userId);

        // 如果是已读，重置会话未读数
        if (ackType == 2) {
            String conversationId = body.getString("conversationId");
            if (conversationId != null) {
                imChatService.resetUnreadCount(userId, conversationId);
            }
        }
    }
}
