package com.zhs.support.impl;

import com.zhs.common.cachekey.im.GroupMembersCacheKey;
import com.zhs.service.support.GroupMemberCacheSupport;
import com.zhs.util.MiniRedisUtil;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MiniGroupMemberCacheSupport implements GroupMemberCacheSupport {

    @Resource
    private MiniRedisUtil miniRedisUtil;

    @Override
    public List<Long> getCachedMemberIds(Long groupId) {
        return miniRedisUtil.get(new GroupMembersCacheKey(groupId));
    }

    @Override
    public void cacheMemberIds(Long groupId, List<Long> memberIds) {
        miniRedisUtil.set(new GroupMembersCacheKey(groupId), memberIds);
    }

    @Override
    public void evictMemberCache(Long groupId) {
        miniRedisUtil.delete(new GroupMembersCacheKey(groupId));
    }
}
