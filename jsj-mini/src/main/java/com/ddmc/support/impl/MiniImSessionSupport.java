package com.ddmc.support.impl;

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
}
