package com.ddmc.netty.protocol;

import lombok.Getter;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * WebSocket 消息类型枚举
 */
@Getter
public enum MsgType {

    AUTH(1, "鉴权"),
    AUTH_RESP(2, "鉴权响应"),
    HEARTBEAT(3, "心跳"),
    CHAT(5, "单聊消息"),
    GROUP_CHAT(6, "群聊消息"),
    MSG_PUSH(7, "服务端推送消息"),
    ACK(8, "消息确认"),
    SYSTEM(9, "系统通知");

    private final int code;
    private final String desc;

    /** code -> MsgType 静态映射，O(1) 查找 */
    private static final Map<Integer, MsgType> CODE_MAP =
            Stream.of(values()).collect(Collectors.toUnmodifiableMap(MsgType::getCode, t -> t));

    MsgType(int code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    public static MsgType of(int code) {
        return CODE_MAP.get(code);
    }
}
