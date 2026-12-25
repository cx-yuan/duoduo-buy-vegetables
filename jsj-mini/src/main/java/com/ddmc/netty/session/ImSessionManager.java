package com.ddmc.netty.session;

import io.netty.channel.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * IM 会话管理器
 * 维护 userId <-> Channel 双向映射
 */
@Slf4j
@Component
public class ImSessionManager {

    /** userId -> Channel 映射 */
    private final ConcurrentHashMap<Long, Channel> onlineUsers = new ConcurrentHashMap<>();

    /**
     * 添加用户会话 —— 同一用户新连接上线时，主动关闭旧连接。
     * 若传入的正是当前已注册的连接（同连接重复鉴权），则不重复关闭当前连接。
     */
    public void addSession(Long userId, Channel channel) {
        if (userId == null || channel == null) {
            return;
        }
        Channel oldChannel = onlineUsers.put(userId, channel);
        if (oldChannel != null && oldChannel != channel && oldChannel.isActive()) {
            log.info("用户 {} 重复登录，关闭旧连接", userId);
            oldChannel.close();
        }
        log.info("用户 {} 上线，当前在线: {}", userId, onlineUsers.size());
    }

    /**
     * 移除用户会话 — 仅当传入的 Channel 与当前存储的一致时才移除，
     * 防止旧连接关闭时误删新连接
     */
    public void removeSession(Long userId, Channel channel) {
        if (userId != null && channel != null) {
            boolean removed = onlineUsers.remove(userId, channel);
            if (removed) {
                log.info("用户 {} 离线，当前在线: {}", userId, onlineUsers.size());
            }
        }
    }

    /**
     * 按用户ID直接移除会话映射（用于会话已失效、连接不可用时的兜底清理）
     */
    public void removeSession(Long userId) {
        if (userId != null) {
            Channel removed = onlineUsers.remove(userId);
            if (removed != null) {
                log.info("用户 {} 会话映射已清理，当前在线: {}", userId, onlineUsers.size());
            }
        }
    }

    /**
     * 获取用户 Channel
     */
    public Channel getChannel(Long userId) {
        return onlineUsers.get(userId);
    }

    /**
     * 判断用户是否在线
     */
    public boolean isOnline(Long userId) {
        Channel channel = onlineUsers.get(userId);
        return channel != null && channel.isActive();
    }

    /**
     * 获取所有在线用户ID
     */
    public Set<Long> getOnlineUserIds() {
        return onlineUsers.keySet();
    }

    /**
     * 获取在线用户数
     */
    public int getOnlineCount() {
        return onlineUsers.size();
    }
}
