package com.ddmc.netty.protocol;

import lombok.Data;

/**
 * 群聊消息体
 */
@Data
public class GroupChatBody {

    /** 群ID */
    private Long groupId;

    /** 消息类型: 1=文本 2=图片 3=语音 4=视频 5=文件 */
    private Integer msgType;

    /** 消息内容 */
    private String content;

    /** 客户端消息ID */
    private String clientMsgId;

    /** 扩展字段JSON */
    private String extra;
}
