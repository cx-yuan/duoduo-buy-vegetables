package com.ddmc.service.support;

import java.util.List;

/**
 * 群成员列表缓存，由 jsj-mini Redis 实现。
 */
public interface GroupMemberCacheSupport {

    List<Long> getCachedMemberIds(Long groupId);

    void cacheMemberIds(Long groupId, List<Long> memberIds);

    void evictMemberCache(Long groupId);
}
