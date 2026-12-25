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
}
