package com.ddmc.service.support;

/**
 * 移动端用户登录 Token 的 Redis Key 约定（供 jsj-service 内部及管理端做 Token 缓存失效使用）。
 *
 * <p>必须与 jsj-mini 的 {@code com.ddmc.common.cachekey.user.TokenCacheKey} 生成的 key 保持一致：
 * {@code jsj-mini:user:Token:{token}}</p>
 */
public final class UserTokenCacheKeys {

    /** Token 缓存 key 前缀 */
    public static final String TOKEN_KEY_PREFIX = "jsj-mini:user:Token:";

    private UserTokenCacheKeys() {
    }

    /**
     * 构造 token 对应的 Redis key
     */
    public static String tokenKey(String token) {
        return TOKEN_KEY_PREFIX + token;
    }
}
