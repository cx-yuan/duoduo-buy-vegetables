package com.ddmc.service.support;

/**
 * 认证相关 Redis / 外部能力由应用层实现，Service 层只依赖接口。
 */
public interface AuthTokenSupport {

    void storeToken(String token, Long userId);

    Long removeTokenAndGetUserId(String token);

    boolean tryAcquireSmsSendLimit(String phone);

    void storeSmsCode(String phone, String code);

    String consumeSmsCode(String phone);

    /**
     * 尝试获取新用户注册互斥锁；成功返回本次锁持有者令牌，失败返回 null。
     * 释放时必须携带同一令牌，避免误删其他请求在锁过期后重新获取的锁。
     */
    String tryAcquireNewUserLock(String lockKey);

    void releaseNewUserLock(String lockKey, String lockToken);

    boolean isDevProfile();
}
