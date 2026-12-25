package com.ddmc.service.im.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.ddmc.service.dto.im.GroupChatCommand;
import com.ddmc.service.dto.im.SingleChatCommand;
import com.ddmc.service.im.ImChatService;
import com.ddmc.service.im.ImGroupService;
import com.ddmc.service.mapper.ImConversationMapper;
import com.ddmc.service.mapper.ImMessageMapper;
import com.ddmc.service.model.ImConversation;
import com.ddmc.service.model.ImMessage;
import com.ddmc.service.support.GroupMemberCacheSupport;
import com.ddmc.service.util.SessionUuidUtil;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@ConditionalOnBean(GroupMemberCacheSupport.class)
public class ImChatServiceImpl implements ImChatService {

    @Resource
    private ImMessageMapper imMessageMapper;

    @Resource
    private ImConversationMapper imConversationMapper;

    @Resource
    private ImGroupService imGroupService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sendMessage(Long senderId, SingleChatCommand command) {
        String conversationId = SessionUuidUtil.generate(senderId, command.getReceiverId());

        Long existingId = findExistingMessageId(senderId, command.getClientMsgId());
        if (existingId != null) {
            return existingId;
        }

        ImMessage message = new ImMessage();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setReceiverId(command.getReceiverId());
        message.setMsgType(command.getMsgType() != null ? command.getMsgType() : 1);
        message.setContent(command.getContent());
        message.setClientMsgId(command.getClientMsgId());
        message.setExtra(command.getExtra());
        message.setStatus(0);
        message.setIsDelete(0);
        try {
            imMessageMapper.insert(message);
        } catch (DuplicateKeyException e) {
            Long retryId = findExistingMessageId(senderId, command.getClientMsgId());
            if (retryId != null) {
                return retryId;
            }
            throw e;
        }

        LocalDateTime now = LocalDateTime.now();
        String summary = buildSummary(message.getMsgType(), message.getContent());

        upsertConversation(senderId, conversationId, 1, command.getReceiverId(),
                message.getId(), summary, now, false);
        upsertConversation(command.getReceiverId(), conversationId, 1, senderId,
                message.getId(), summary, now, true);

        return message.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long sendGroupMessage(Long senderId, GroupChatCommand command) {
        String conversationId = "group_" + command.getGroupId();

        Long existingId = findExistingMessageId(senderId, command.getClientMsgId());
        if (existingId != null) {
            return existingId;
        }

        ImMessage message = new ImMessage();
        message.setConversationId(conversationId);
        message.setSenderId(senderId);
        message.setGroupId(command.getGroupId());
        message.setMsgType(command.getMsgType() != null ? command.getMsgType() : 1);
        message.setContent(command.getContent());
        message.setClientMsgId(command.getClientMsgId());
        message.setExtra(command.getExtra());
        message.setStatus(0);
        message.setIsDelete(0);
        try {
            imMessageMapper.insert(message);
        } catch (DuplicateKeyException e) {
            Long retryId = findExistingMessageId(senderId, command.getClientMsgId());
            if (retryId != null) {
                return retryId;
            }
            throw e;
        }

        LocalDateTime now = LocalDateTime.now();
        String summary = buildSummary(message.getMsgType(), message.getContent());

        List<Long> memberIds = imGroupService.getMemberUserIds(command.getGroupId());
        for (Long memberId : memberIds) {
            boolean incrementUnread = !memberId.equals(senderId);
            upsertConversation(memberId, conversationId, 2, command.getGroupId(),
                    message.getId(), summary, now, incrementUnread);
        }

        return message.getId();
    }

    @Override
    public void updateMessageStatus(Long msgId, Integer status, Long operatorId) {
        if (status == null || (status != 1 && status != 2)) {
            log.warn("非法的消息状态值: {}", status);
            return;
        }
        ImMessage message = imMessageMapper.selectById(msgId);
        if (message == null) {
            return;
        }
        if (operatorId != null && !operatorId.equals(message.getReceiverId())) {
            log.warn("用户 {} 尝试修改非自己的消息 {} 状态", operatorId, msgId);
            return;
        }

        LambdaUpdateWrapper<ImMessage> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ImMessage::getId, msgId)
                .lt(ImMessage::getStatus, status)
                .set(ImMessage::getStatus, status);
        imMessageMapper.update(null, wrapper);
    }

    @Override
    public void resetUnreadCount(Long userId, String conversationId) {
        LambdaUpdateWrapper<ImConversation> wrapper = new LambdaUpdateWrapper<>();
        wrapper.eq(ImConversation::getUserId, userId)
                .eq(ImConversation::getConversationId, conversationId)
                .set(ImConversation::getUnreadCount, 0);
        imConversationMapper.update(null, wrapper);
    }

    private Long findExistingMessageId(Long senderId, String clientMsgId) {
        if (senderId == null || clientMsgId == null || clientMsgId.isBlank()) {
            return null;
        }
        ImMessage existing = imMessageMapper.selectOne(new LambdaQueryWrapper<ImMessage>()
                .eq(ImMessage::getSenderId, senderId)
                .eq(ImMessage::getClientMsgId, clientMsgId)
                .select(ImMessage::getId)
                .last("limit 1"));
        return existing != null ? existing.getId() : null;
    }

    private void upsertConversation(Long userId, String conversationId, Integer type,
                                    Long targetId, Long lastMsgId, String summary,
                                    LocalDateTime msgTime, boolean incrementUnread) {
        LambdaQueryWrapper<ImConversation> query = new LambdaQueryWrapper<>();
        query.eq(ImConversation::getUserId, userId)
                .eq(ImConversation::getConversationId, conversationId);
        ImConversation existing = imConversationMapper.selectOne(query);

        if (existing == null) {
            try {
                ImConversation conv = new ImConversation();
                conv.setConversationId(conversationId);
                conv.setType(type);
                conv.setUserId(userId);
                conv.setTargetId(targetId);
                conv.setLastMsgId(lastMsgId);
                conv.setLastMsgContent(summary);
                conv.setLastMsgTime(msgTime);
                conv.setUnreadCount(incrementUnread ? 1 : 0);
                conv.setIsTop(0);
                conv.setIsMute(0);
                conv.setIsDelete(0);
                imConversationMapper.insert(conv);
                return;
            } catch (DuplicateKeyException e) {
                log.debug("会话并发插入冲突，转为更新: userId={}, convId={}", userId, conversationId);
            }
        }

        LambdaUpdateWrapper<ImConversation> update = new LambdaUpdateWrapper<>();
        update.eq(ImConversation::getUserId, userId)
                .eq(ImConversation::getConversationId, conversationId)
                .set(ImConversation::getLastMsgId, lastMsgId)
                .set(ImConversation::getLastMsgContent, summary)
                .set(ImConversation::getLastMsgTime, msgTime)
                .set(ImConversation::getIsDelete, 0);
        if (incrementUnread) {
            update.setSql("unread_count = unread_count + 1");
        }
        imConversationMapper.update(null, update);
    }

    private String buildSummary(Integer msgType, String content) {
        if (msgType == null || msgType == 1) {
            return content != null && content.length() > 50 ? content.substring(0, 50) + "..." : content;
        }
        return switch (msgType) {
            case 2 -> "[图片]";
            case 3 -> "[语音]";
            case 4 -> "[视频]";
            case 5 -> "[文件]";
            case 6 -> "[系统通知]";
            default -> "[消息]";
        };
    }
}
