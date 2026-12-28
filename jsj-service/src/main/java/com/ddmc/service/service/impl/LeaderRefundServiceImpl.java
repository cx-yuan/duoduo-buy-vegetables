package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.dto.refund.LeaderRefundDetailVo;
import com.ddmc.service.dto.refund.LeaderRefundListVo;
import com.ddmc.service.dto.refund.LeaderRefundQuery;
import com.ddmc.service.dto.refund.OrderBatchInfoRow;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.service.ILeaderRefundService;
import com.ddmc.service.support.RefundConstants;
import com.ddmc.service.support.RefundRuleSupport;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 团长端售后记录查询服务实现（L07，只读）
 *
 * <p>所有查询均按当前登录后台账号解析的真实团长所属自提点隔离，不信任客户端团长ID；
 * 团长仅具备查询权限，不提供审核、退款执行、金额修改或库存操作。</p>
 */
@Service
@Slf4j
public class LeaderRefundServiceImpl implements ILeaderRefundService {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    @Resource
    private ILeaderManageService leaderManageService;
    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;

    @Override
    public List<LeaderRefundListVo> selectRefundList(Long leaderId, LeaderRefundQuery query) {
        if (leaderId == null) {
            throw new BusinessException("未获取到团长信息");
        }
        LeaderRefundQuery condition = normalizeQuery(query);
        List<LeaderRefundListVo> list = ddRefundMapper.selectLeaderRefundList(leaderId, condition);
        if (list == null) {
            return new ArrayList<>();
        }
        if (list.isEmpty()) {
            // 保留 PageHelper 原始分页对象（Page 为 List 子类，携带 total），避免空页丢失总记录数
            return list;
        }
        List<Long> orderIds = new ArrayList<>();
        for (LeaderRefundListVo vo : list) {
            if (vo.getOrderId() != null && !orderIds.contains(vo.getOrderId())) {
                orderIds.add(vo.getOrderId());
            }
        }
        Map<Long, List<OrderItemVo>> itemMap = loadOrderItemMap(orderIds);
        Map<Long, OrderBatchInfoRow> batchMap = loadBatchInfoMap(orderIds);
        for (LeaderRefundListVo vo : list) {
            vo.setConsumerPhone(maskPhone(vo.getConsumerPhone()));
            vo.setItems(itemMap.getOrDefault(vo.getOrderId(), new ArrayList<>()));
            OrderBatchInfoRow batchInfo = batchMap.get(vo.getOrderId());
            vo.setWaitReason(RefundRuleSupport.resolveWaitReason(vo.getStatus(), vo.getOrderStatus(),
                    vo.getPayStatus(), batchInfo == null ? null : batchInfo.getBatchStatus()));
        }
        return list;
    }

    @Override
    public LeaderRefundDetailVo selectRefundDetail(Long sysUserId, Long refundId) {
        if (refundId == null) {
            throw new BusinessException("退款记录ID不能为空");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        LeaderRefundDetailVo detail = ddRefundMapper.selectLeaderRefundDetail(refundId, leader.getId());
        if (detail == null) {
            throw new BusinessException("退款记录不存在或无权查看");
        }
        detail.setConsumerPhone(maskPhone(detail.getConsumerPhone()));
        detail.setImageUrls(parseProofPaths(detail.getImageUrlsText()));
        detail.setItems(loadOrderItemMap(Collections.singletonList(detail.getOrderId()))
                .getOrDefault(detail.getOrderId(), new ArrayList<>()));
        OrderBatchInfoRow batchInfo = loadBatchInfoMap(Collections.singletonList(detail.getOrderId()))
                .get(detail.getOrderId());
        detail.setWaitReason(RefundRuleSupport.resolveWaitReason(detail.getStatus(), detail.getOrderStatus(),
                detail.getPayStatus(), batchInfo == null ? null : batchInfo.getBatchStatus()));
        return detail;
    }

    // ==================== 内部方法 ====================

    private LeaderRefundQuery normalizeQuery(LeaderRefundQuery query) {
        LeaderRefundQuery condition = query == null ? new LeaderRefundQuery() : query;
        String refundNo = condition.getRefundNo() == null ? null : condition.getRefundNo().trim();
        String orderNo = condition.getOrderNo() == null ? null : condition.getOrderNo().trim();
        condition.setRefundNo(StringUtils.hasText(refundNo) ? refundNo : null);
        condition.setOrderNo(StringUtils.hasText(orderNo) ? orderNo : null);
        if (condition.getStatus() != null && !RefundConstants.isValidStatus(condition.getStatus())) {
            throw new BusinessException("退款状态筛选不合法");
        }
        String beginTime = condition.getBeginTime() == null ? null : condition.getBeginTime().trim();
        String endTime = condition.getEndTime() == null ? null : condition.getEndTime().trim();
        if (StringUtils.hasText(beginTime) && beginTime.length() == 10) {
            beginTime = beginTime + " 00:00:00";
        }
        if (StringUtils.hasText(endTime) && endTime.length() == 10) {
            endTime = endTime + " 23:59:59";
        }
        condition.setBeginTime(StringUtils.hasText(beginTime) ? beginTime : null);
        condition.setEndTime(StringUtils.hasText(endTime) ? endTime : null);
        return condition;
    }

    private Map<Long, List<OrderItemVo>> loadOrderItemMap(List<Long> orderIds) {
        Map<Long, List<OrderItemVo>> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .in(DdOrderItem::getOrderId, orderIds)
                .orderByAsc(DdOrderItem::getId));
        if (items != null) {
            for (DdOrderItem item : items) {
                OrderItemVo vo = new OrderItemVo();
                vo.setId(item.getId());
                vo.setSpuId(item.getSpuId());
                vo.setSkuId(item.getSkuId());
                vo.setSpuName(item.getSpuName());
                vo.setSkuName(item.getSkuName());
                vo.setSpecText(item.getSpecText());
                vo.setUnitName(item.getUnitName());
                vo.setImageUrl(item.getImageUrl());
                vo.setUnitPriceCent(item.getUnitPriceCent());
                vo.setQuantity(item.getQuantity());
                vo.setAmountCent(item.getAmountCent());
                map.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(vo);
            }
        }
        return map;
    }

    private Map<Long, OrderBatchInfoRow> loadBatchInfoMap(List<Long> orderIds) {
        Map<Long, OrderBatchInfoRow> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<OrderBatchInfoRow> rows = ddDeliveryBatchOrderMapper.selectOrderBatchInfos(orderIds);
        if (rows != null) {
            for (OrderBatchInfoRow row : rows) {
                if (row.getOrderId() != null) {
                    map.put(row.getOrderId(), row);
                }
            }
        }
        return map;
    }

    private List<String> parseProofPaths(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            List<String> list = JSON_MAPPER.readValue(json, new TypeReference<List<String>>() {
            });
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            log.warn("解析退款凭证图片列表失败", e);
            return new ArrayList<>();
        }
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return null;
        }
        String value = phone.trim();
        if (value.length() < 7) {
            return "***";
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }
}
