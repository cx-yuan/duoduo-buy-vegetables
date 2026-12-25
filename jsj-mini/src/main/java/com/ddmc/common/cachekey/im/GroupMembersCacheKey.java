package com.ddmc.common.cachekey.im;

import com.ddmc.common.cachekey.ImModuleCacheKey;

import java.util.concurrent.TimeUnit;

/**
 * 群成员列表 CacheKey
 * <p>最终 key：<code>jsj-mini:im:GroupMembers:{groupId}</code>
 * <p>过期时间：5 分钟（大群高频访问，短 TTL 降低一致性风险）
 */
public class GroupMembersCacheKey extends ImModuleCacheKey {

    private static final long EXPIRE_MINUTES = 5;

    private final Long groupId;

    public GroupMembersCacheKey(Long groupId) {
        this.groupId = groupId;
    }

    @Override
    protected String getSuffixKey() {
        return String.valueOf(groupId);
    }

    @Override
    public long getExpireTime() {
        return EXPIRE_MINUTES;
    }

    @Override
    public TimeUnit getExpireTimeUnit() {
        return TimeUnit.MINUTES;
    }
}
