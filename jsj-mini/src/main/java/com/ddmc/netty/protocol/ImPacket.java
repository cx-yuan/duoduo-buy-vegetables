package com.ddmc.netty.protocol;

import lombok.Data;

/**
 * WebSocket JSON 协议信封
 *
 * 所有 WebSocket 通信使用统一格式：
 * {"msgType": 1, "requestId": "uuid", "timestamp": 1714000000, "body": {...}}
 */
@Data
public class ImPacket {

    /** 消息类型 {@link MsgType} */
    private Integer msgType;

    /** 请求唯一ID（客户端生成，用于关联 ACK） */
    private String requestId;

    /** 时间戳（毫秒） */
    private Long timestamp;

    /** 消息体（不同 msgType 对应不同结构） */
    private Object body;
}
