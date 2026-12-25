package com.ddmc.netty.handler;

import com.ddmc.netty.protocol.ImPacket;
import com.ddmc.netty.protocol.MsgType;
import io.netty.channel.ChannelHandlerContext;

/**
 * IM 消息处理器接口
 */
public interface IImHandler {

    /** 声明处理的消息类型 */
    MsgType supportType();

    /** 处理消息 */
    void handle(ChannelHandlerContext ctx, ImPacket packet);
}
