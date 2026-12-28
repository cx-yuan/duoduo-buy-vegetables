package com.ddmc.service.service.impl;

import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.feedback.AdminFeedbackDetailVo;
import com.ddmc.service.dto.feedback.AdminFeedbackListVo;
import com.ddmc.service.dto.feedback.AdminFeedbackQuery;
import com.ddmc.service.dto.feedback.FeedbackSkuSnapshotRow;
import com.ddmc.service.mapper.DdDeliveryBatchMapper;
import com.ddmc.service.mapper.DdDeliveryFeedbackMapper;
import com.ddmc.service.service.IDeliveryFeedbackManageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 后台配送异常反馈查询服务实现（A12，只读）
 */
@Service
@Slf4j
public class DeliveryFeedbackManageServiceImpl implements IDeliveryFeedbackManageService {

    @Resource
    private DdDeliveryFeedbackMapper ddDeliveryFeedbackMapper;
    @Resource
    private DdDeliveryBatchMapper ddDeliveryBatchMapper;

    @Override
    public List<AdminFeedbackListVo> selectFeedbackList(AdminFeedbackQuery query) {
        AdminFeedbackQuery condition = normalizeQuery(query);
        List<AdminFeedbackListVo> list = ddDeliveryFeedbackMapper.selectAdminFeedbackList(condition);
        if (list == null) {
            return new ArrayList<>();
        }
        if (list.isEmpty()) {
            // 保留 PageHelper 原始分页对象（Page 为 List 子类，携带 total），避免空页丢失总记录数
            return list;
        }
        // 批量加载本页涉及批次的商品快照（应配送数量、商品名称/规格等），避免 N+1
        Set<Long> batchIds = new HashSet<>();
        for (AdminFeedbackListVo vo : list) {
            if (vo.getBatchId() != null && vo.getSkuId() != null) {
                batchIds.add(vo.getBatchId());
            }
        }
        Map<String, FeedbackSkuSnapshotRow> snapshotMap = new HashMap<>();
        if (!batchIds.isEmpty()) {
            List<FeedbackSkuSnapshotRow> rows = ddDeliveryBatchMapper.selectFeedbackSkuSnapshots(new ArrayList<>(batchIds));
            if (rows != null) {
                for (FeedbackSkuSnapshotRow row : rows) {
                    snapshotMap.put(row.getBatchId() + "|" + row.getSkuId(), row);
                }
            }
        }
        for (AdminFeedbackListVo vo : list) {
            if (vo.getSkuId() == null) {
                continue;
            }
            FeedbackSkuSnapshotRow snapshot = snapshotMap.get(vo.getBatchId() + "|" + vo.getSkuId());
            if (snapshot != null) {
                vo.setSpuName(snapshot.getSpuName());
                vo.setSkuName(snapshot.getSkuName());
                vo.setSpecText(snapshot.getSpecText());
                vo.setUnitName(snapshot.getUnitName());
                vo.setImageUrl(snapshot.getImageUrl());
                vo.setDeliverQuantity(snapshot.getDeliverQuantity());
            }
        }
        return list;
    }

    @Override
    public AdminFeedbackDetailVo selectFeedbackDetail(Long feedbackId) {
        if (feedbackId == null) {
            throw new BusinessException("反馈记录ID不能为空");
        }
        AdminFeedbackDetailVo detail = ddDeliveryFeedbackMapper.selectAdminFeedbackDetail(feedbackId);
        if (detail == null) {
            throw new BusinessException("反馈记录不存在");
        }
        if (detail.getSkuId() != null) {
            List<FeedbackSkuSnapshotRow> rows = ddDeliveryBatchMapper.selectFeedbackSkuSnapshots(
                    java.util.Collections.singletonList(detail.getBatchId()));
            if (rows != null) {
                for (FeedbackSkuSnapshotRow row : rows) {
                    if (detail.getSkuId().equals(row.getSkuId())) {
                        detail.setSpuName(row.getSpuName());
                        detail.setSkuName(row.getSkuName());
                        detail.setSpecText(row.getSpecText());
                        detail.setUnitName(row.getUnitName());
                        detail.setImageUrl(row.getImageUrl());
                        detail.setDeliverQuantity(row.getDeliverQuantity());
                        break;
                    }
                }
            }
            detail.setAbnormalQuantity(ddDeliveryFeedbackMapper.sumAbnormalQuantityBySku(detail.getBatchId(), detail.getSkuId()));
        } else {
            detail.setAbnormalQuantity(0);
        }
        return detail;
    }

    private AdminFeedbackQuery normalizeQuery(AdminFeedbackQuery query) {
        AdminFeedbackQuery condition = query == null ? new AdminFeedbackQuery() : query;
        String batchNo = condition.getBatchNo() == null ? null : condition.getBatchNo().trim();
        condition.setBatchNo(StringUtils.hasText(batchNo) ? batchNo : null);
        Integer feedbackType = condition.getFeedbackType();
        if (feedbackType != null && feedbackType != 1 && feedbackType != 2 && feedbackType != 3) {
            throw new BusinessException("异常类型筛选不合法");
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
}
