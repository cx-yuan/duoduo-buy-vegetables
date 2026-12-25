package com.ddmc.netty.session;

import io.netty.channel.Channel;
import io.netty.util.AttributeKey;

/**
 * Channel 属性常量
 */
public class ImChannelAttrKeys {

    public static final AttributeKey<Long> USER_ID = AttributeKey.valueOf("userId");
    public static final AttributeKey<Boolean> AUTHENTICATED = AttributeKey.valueOf("authenticated");
    public static final AttributeKey<Long> LAST_HEARTBEAT = AttributeKey.valueOf("lastHeartbeat");
    /** 鉴权时使用的登录 Token，用于后续消息校验账号/会话是否仍有效 */
    public static final AttributeKey<String> TOKEN = AttributeKey.valueOf("token");

    public static Long getUserId(Channel channel) {
        return channel.attr(USER_ID).get();
    }

    public static void setUserId(Channel channel, Long userId) {
        channel.attr(USER_ID).set(userId);
    }

    public static boolean isAuthenticated(Channel channel) {
        Boolean auth = channel.attr(AUTHENTICATED).get();
        return auth != null && auth;
    }

    public static void setAuthenticated(Channel channel, boolean authenticated) {
        channel.attr(AUTHENTICATED).set(authenticated);
    }

    public static void setLastHeartbeat(Channel channel, long timestamp) {
        channel.attr(LAST_HEARTBEAT).set(timestamp);
    }

    public static String getToken(Channel channel) {
        return channel.attr(TOKEN).get();
    }

    public static void setToken(Channel channel, String token) {
        channel.attr(TOKEN).set(token);
    }
}
