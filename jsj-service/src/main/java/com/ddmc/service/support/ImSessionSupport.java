package com.ddmc.service.support;

/**
 * IM 会话断开，由 jsj-mini Netty 运行时实现。
 */
public interface ImSessionSupport {

    void disconnectUser(Long userId);
}
