package com.zhs.netty.handler;

import com.zhs.netty.protocol.ImPacket;
import com.zhs.netty.protocol.MsgType;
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
