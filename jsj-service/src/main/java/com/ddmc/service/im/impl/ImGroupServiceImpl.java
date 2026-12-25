package com.ddmc.service.im.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.ddmc.service.im.ImGroupService;
import com.ddmc.service.mapper.ImGroupMemberMapper;
import com.ddmc.service.model.ImGroupMember;
import com.ddmc.service.support.GroupMemberCacheSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@ConditionalOnBean(GroupMemberCacheSupport.class)
public class ImGroupServiceImpl implements ImGroupService {

    @Resource
    private ImGroupMemberMapper imGroupMemberMapper;

    @Resource
    private GroupMemberCacheSupport groupMemberCacheSupport;

    @Override
    public boolean isMember(Long groupId, Long userId) {
        LambdaQueryWrapper<ImGroupMember> query = new LambdaQueryWrapper<>();
        query.eq(ImGroupMember::getGroupId, groupId)
                .eq(ImGroupMember::getUserId, userId)
                .eq(ImGroupMember::getIsDelete, 0);
        return imGroupMemberMapper.selectCount(query) > 0;
    }

    @Override
    public List<Long> getMemberUserIds(Long groupId) {
        List<Long> cached = groupMemberCacheSupport.getCachedMemberIds(groupId);
        if (cached != null) {
            return cached;
        }
        List<Long> ids = loadMemberUserIdsFromDb(groupId);
        groupMemberCacheSupport.cacheMemberIds(groupId, ids);
        return ids;
    }

    @Override
    public void invalidateMemberCache(Long groupId) {
        groupMemberCacheSupport.evictMemberCache(groupId);
    }

    private List<Long> loadMemberUserIdsFromDb(Long groupId) {
        LambdaQueryWrapper<ImGroupMember> query = new LambdaQueryWrapper<>();
        query.eq(ImGroupMember::getGroupId, groupId)
                .eq(ImGroupMember::getIsDelete, 0)
                .select(ImGroupMember::getUserId);
        return imGroupMemberMapper.selectList(query)
                .stream()
                .map(ImGroupMember::getUserId)
                .toList();
    }
}
