package com.zhs.service.im;

import com.zhs.service.dto.im.GroupChatCommand;
import com.zhs.service.dto.im.SingleChatCommand;

/**
 * IM 聊天 Service
 */
public interface ImChatService {

    Long sendMessage(Long senderId, SingleChatCommand command);

    Long sendGroupMessage(Long senderId, GroupChatCommand command);

    void updateMessageStatus(Long msgId, Integer status, Long operatorId);

    void resetUnreadCount(Long userId, String conversationId);
}
