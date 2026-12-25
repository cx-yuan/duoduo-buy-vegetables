package com.ddmc.service.support;

/**
 * IM 会话断开，由 jsj-mini Netty 运行时实现。
 */
public interface ImSessionSupport {

    void disconnectUser(Long userId);

    /**
     * 仅断开使用指定登录 Token 建立的连接：当旧 Token 过期/退出时，不误关闭同一用户重新登录后的新连接。
     *
     * @param userId 用户ID
     * @param token  失效的登录Token
     */
    void disconnectByToken(Long userId, String token);
}
