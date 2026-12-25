package com.ddmc.common.cachekey;

/**
 * IM 模块 CacheKey 基类 — 所有 IM 相关 key 继承此类。
 * 模块前缀固定为 "im"，最终 key 形如 "jsj-mini:im:xxx:yyy"。
 */
public abstract class ImModuleCacheKey extends MiniCacheKey {

    @Override
    protected final String getModulePrefix() {
        return "im";
    }
}
