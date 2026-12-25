package com.ddmc.support.impl;

import com.ddmc.netty.session.ImChannelAttrKeys;
import com.ddmc.netty.session.ImSessionManager;
import com.ddmc.service.support.ImSessionSupport;
import io.netty.channel.Channel;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component
public class MiniImSessionSupport implements ImSessionSupport {

    @Resource
    private ImSessionManager imSessionManager;

    @Override
    public void disconnectUser(Long userId) {
        Channel channel = imSessionManager.getChannel(userId);
        if (channel != null && channel.isActive()) {
            channel.close();
        }
    }

    @Override
    public void disconnectByToken(Long userId, String token) {
        if (userId == null || token == null || token.isBlank()) {
            return;
        }
        Channel channel = imSessionManager.getChannel(userId);
        if (channel == null || !channel.isActive()) {
            return;
        }
        // 仅当当前连接使用的正是该失效 Token 时才断开，避免误关同一用户新登录后的有效连接
        String channelToken = ImChannelAttrKeys.getToken(channel);
        if (token.equals(channelToken)) {
            ImChannelAttrKeys.setAuthenticated(channel, false);
            imSessionManager.removeSession(userId, channel);
            channel.close();
        }
    }
}
