package com.ddmc.netty.protocol;

import lombok.Data;

/**
 * 聊天消息体（单聊）
 */
@Data
public class ChatBody {

    /** 接收者用户ID */
    private Long receiverId;

    /** 消息类型: 1=文本 2=图片 3=语音 4=视频 5=文件 */
    private Integer msgType;

    /** 消息内容（文本为纯文本，媒体为JSON含url等） */
    private String content;

    /** 客户端消息ID（用于去重） */
    private String clientMsgId;

    /** 扩展字段JSON */
    private String extra;
}
