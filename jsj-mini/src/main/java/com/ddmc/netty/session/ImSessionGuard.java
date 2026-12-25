package com.ddmc.netty.session;

import com.ddmc.service.auth.AuthService;
import io.netty.channel.Channel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * IM 连接登录态守卫：校验连接对应的登录会话与账号状态是否仍有效，
 * 并在失效时关闭连接、清理会话映射（账号被禁用、Token 被撤销、会话过期）。
 */
@Slf4j
@Component
public class ImSessionGuard {

    @Resource
    private AuthService authService;

    @Resource
    private ImSessionManager sessionManager;

    /**
     * 判断连接登录态是否仍有效（纯校验，不关闭连接）：
     * 连接已认证、保存的 Token 仍对应有效会话，且账号未删除、状态正常、用户ID一致。
     */
    public boolean isSessionValid(Channel channel) {
        if (channel == null || !channel.isActive() || !ImChannelAttrKeys.isAuthenticated(channel)) {
            return false;
        }
        String token = ImChannelAttrKeys.getToken(channel);
        Long userId = ImChannelAttrKeys.getUserId(channel);
        if (token == null || token.isBlank() || userId == null) {
            return false;
        }
        Long activeUserId = authService.resolveActiveUserId(token);
        return activeUserId != null && activeUserId.equals(userId);
    }

    /**
     * 使失效连接下线：取消认证标记、清理会话映射并关闭连接
     */
    public void invalidate(Channel channel) {
        if (channel == null) {
            return;
        }
        Long userId = ImChannelAttrKeys.getUserId(channel);
        ImChannelAttrKeys.setAuthenticated(channel, false);
        if (userId != null) {
            sessionManager.removeSession(userId, channel);
        }
        if (channel.isActive()) {
            channel.close();
        }
    }

    /**
     * 定期清理登录态已失效的在线连接（账号被禁用、Token 被撤销或会话过期），
     * 不依赖客户端后续消息即可及时断开并清理会话映射。
     */
    @Scheduled(fixedDelay = 30000L)
    public void evictInvalidSessions() {
        List<Long> onlineUserIds = new ArrayList<>(sessionManager.getOnlineUserIds());
        int evicted = 0;
        for (Long userId : onlineUserIds) {
            Channel channel = sessionManager.getChannel(userId);
            if (channel == null) {
                // 映射已不存在（可能刚被并发清理），不再按 userId 无条件删除，避免误删并发建立的新连接映射
                continue;
            }
            if (!channel.isActive()) {
                sessionManager.removeSession(userId, channel);
                continue;
            }
            if (!isSessionValid(channel)) {
                invalidate(channel);
                evicted++;
            }
        }
        if (evicted > 0) {
            log.info("已清理 {} 个登录态失效的 WebSocket 连接", evicted);
        }
    }
}
