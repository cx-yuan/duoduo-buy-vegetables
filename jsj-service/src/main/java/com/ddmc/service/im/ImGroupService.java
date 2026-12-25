package com.ddmc.service.im;

import java.util.List;

/**
 * IM 群组 Service
 */
public interface ImGroupService {

    boolean isMember(Long groupId, Long userId);

    List<Long> getMemberUserIds(Long groupId);

    void invalidateMemberCache(Long groupId);
}
