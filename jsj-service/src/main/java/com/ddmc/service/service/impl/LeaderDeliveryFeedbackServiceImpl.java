package com.ddmc.service.service.impl;

import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.feedback.DeliveryFeedbackCreateCommand;
import com.ddmc.service.dto.feedback.FeedbackAbnormalSkuRow;
import com.ddmc.service.dto.feedback.FeedbackBatchOptionVo;
import com.ddmc.service.dto.feedback.FeedbackBatchSummaryVo;
import com.ddmc.service.dto.feedback.FeedbackSkuSnapshotRow;
import com.ddmc.service.dto.feedback.FeedbackSkuSummaryVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackDetailVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackListVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackQuery;
import com.ddmc.service.mapper.DdDeliveryBatchMapper;
import com.ddmc.service.mapper.DdDeliveryFeedbackMapper;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.model.DdDeliveryBatch;
import com.ddmc.service.model.DdDeliveryFeedback;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.service.ILeaderDeliveryFeedbackService;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.support.OrderConstants;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 团长端配送异常反馈服务实现（L06）
 *
 * <p>业务规则：</p>
 * <ul>
 *     <li>仅允许对配送中(1)/已收货(2)的真实配送批次提交反馈，且只能处理本人负责自提点的批次</li>
 *     <li>商品选项必须来自该批次订单商品汇总（订单明细历史快照），不能从商品库随意选择</li>
 *     <li>短缺(1)/破损(2)必须选择 SKU 并填写正整数数量；同批次同 SKU 短缺+破损累计不得超过应配送数量</li>
 *     <li>其他异常(3)可不选商品；如填写商品或数量则必须同时提供并校验 SKU 与数量</li>
 *     <li>异常说明必填（去除首尾空格非空），最长 500 字符</li>
 *     <li>提交事务锁序：dd_leader -> dd_pickup_point -> dd_delivery_batch（批次行锁串行化数量累计与写入）</li>
 *     <li>防止完全相同的反馈请求重复生成记录；反馈不修改库存、订单、支付、配送或核销状态</li>
 * </ul>
 */
@Service
@Slf4j
public class LeaderDeliveryFeedbackServiceImpl implements ILeaderDeliveryFeedbackService {

    /** 异常类型：商品短缺 */
    private static final int TYPE_SHORTAGE = 1;
    /** 异常类型：商品破损 */
    private static final int TYPE_DAMAGE = 2;
    /** 异常类型：其他异常 */
    private static final int TYPE_OTHER = 3;
    /** 异常说明最大长度 */
    private static final int MAX_CONTENT_LENGTH = 500;
    private static final DateTimeFormatter DATE_FORMATTER = OrderConstants.DATE_FORMATTER;

    @Resource
    private ILeaderManageService leaderManageService;
    @Resource
    private DdLeaderMapper ddLeaderMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    @Resource
    private DdDeliveryBatchMapper ddDeliveryBatchMapper;
    @Resource
    private DdDeliveryFeedbackMapper ddDeliveryFeedbackMapper;

    // ==================== 批次选项与商品汇总 ====================

    @Override
    public List<FeedbackBatchOptionVo> selectBatchOptions(Long sysUserId) {
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        List<FeedbackBatchOptionVo> list = ddDeliveryFeedbackMapper.selectLeaderFeedbackBatchOptions(leader.getId());
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public FeedbackBatchSummaryVo selectBatchSummary(Long sysUserId, Long batchId) {
        if (batchId == null) {
            throw new BusinessException("配送批次ID不能为空");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        DdDeliveryBatch batch = ddDeliveryBatchMapper.selectById(batchId);
        if (batch == null) {
            throw new BusinessException("配送批次不存在或无权查看");
        }
        DdPickupPoint point = batch.getPickupPointId() == null ? null : ddPickupPointMapper.selectById(batch.getPickupPointId());
        if (point == null || !Objects.equals(point.getLeaderId(), leader.getId())) {
            throw new BusinessException("配送批次不存在或无权查看");
        }
        if (!isFeedbackAllowedStatus(batch.getStatus())) {
            throw new BusinessException("仅配送中或已收货的配送批次可提交异常反馈");
        }
        FeedbackBatchSummaryVo vo = new FeedbackBatchSummaryVo();
        vo.setBatchId(batch.getId());
        vo.setBatchNo(batch.getBatchNo());
        vo.setPickupPointId(point.getId());
        vo.setPickupPointName(point.getPointName());
        vo.setPickupPointAddress(buildFullAddress(point));
        vo.setPickupDate(formatPickupDate(batch.getPickupDate()));
        vo.setStatus(batch.getStatus());
        vo.setDispatchTime(batch.getDispatchTime());
        vo.setReceiveTime(batch.getReceiveTime());
        vo.setSkuList(buildSkuSummary(batch.getId()));
        return vo;
    }

    // ==================== 提交异常反馈 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Long submitFeedback(Long sysUserId, DeliveryFeedbackCreateCommand command) {
        if (sysUserId == null) {
            throw new BusinessException("未获取到登录账号信息");
        }
        if (command == null) {
            throw new BusinessException("反馈参数不能为空");
        }
        Long batchId = command.getBatchId();
        if (batchId == null) {
            throw new BusinessException("请选择配送批次");
        }
        Integer feedbackType = command.getFeedbackType();
        if (!isValidFeedbackType(feedbackType)) {
            throw new BusinessException("异常类型不合法");
        }
        String content = command.getContent() == null ? "" : command.getContent().trim();
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("异常说明不能为空");
        }
        if (content.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException("异常说明长度不能超过" + MAX_CONTENT_LENGTH + "个字符");
        }
        Long skuId = command.getSkuId();
        Integer quantity = command.getQuantity();
        // 异常类型与商品/数量组合校验
        if (feedbackType == TYPE_SHORTAGE || feedbackType == TYPE_DAMAGE) {
            if (skuId == null) {
                throw new BusinessException("商品短缺或破损必须选择涉及商品");
            }
            if (quantity == null || quantity <= 0) {
                throw new BusinessException("异常数量必须为正整数");
            }
        } else {
            // 其他异常：允许不选商品；如填写商品或数量则必须同时提供并校验
            if (skuId == null && quantity != null) {
                throw new BusinessException("填写异常数量时必须选择涉及商品");
            }
            if (skuId != null && (quantity == null || quantity <= 0)) {
                throw new BusinessException("选择涉及商品时异常数量必须为正整数");
            }
        }

        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        // 统一锁顺序：dd_leader -> dd_pickup_point -> dd_delivery_batch
        DdLeader lockedLeader = ddLeaderMapper.lockById(leader.getId());
        if (lockedLeader == null) {
            throw new BusinessException("当前账号未绑定有效团长或账号/角色已失效，请联系平台管理员");
        }
        DdLeader validLeader = ddLeaderMapper.selectValidLeaderBySysUserId(sysUserId);
        if (validLeader == null || !Objects.equals(validLeader.getId(), lockedLeader.getId())
                || !Objects.equals(lockedLeader.getStatus(), 1)) {
            throw new BusinessException("当前账号未绑定有效团长或账号/角色已失效，请联系平台管理员");
        }
        DdDeliveryBatch batchSnapshot = ddDeliveryBatchMapper.selectById(batchId);
        if (batchSnapshot == null) {
            throw new BusinessException("配送批次不存在或无权操作");
        }
        DdPickupPoint lockedPoint = batchSnapshot.getPickupPointId() == null ? null
                : ddPickupPointMapper.lockById(batchSnapshot.getPickupPointId());
        if (lockedPoint == null || !Objects.equals(lockedPoint.getLeaderId(), lockedLeader.getId())) {
            throw new BusinessException("配送批次不存在或无权操作");
        }
        // 批次行锁串行化同批次反馈的数量校验与写入，防止并发累计超量或重复提交
        DdDeliveryBatch batch = ddDeliveryBatchMapper.lockBatchById(batchId);
        if (batch == null || !Objects.equals(batch.getPickupPointId(), lockedPoint.getId())) {
            throw new BusinessException("配送批次不存在或无权操作");
        }
        if (!isFeedbackAllowedStatus(batch.getStatus())) {
            throw new BusinessException("仅配送中或已收货的配送批次可提交异常反馈");
        }

        // 商品必须来自该批次订单明细历史快照汇总
        if (skuId != null) {
            Map<Long, FeedbackSkuSnapshotRow> skuMap = loadBatchSkuSnapshotMap(batchId);
            FeedbackSkuSnapshotRow sku = skuMap.get(skuId);
            if (sku == null) {
                throw new BusinessException("所选商品不属于该配送批次");
            }
            int deliverQuantity = sku.getDeliverQuantity() == null ? 0 : sku.getDeliverQuantity();
            if (quantity > deliverQuantity) {
                throw new BusinessException("异常数量不能超过该商品应配送数量（应配送" + deliverQuantity + "）");
            }
            if (feedbackType == TYPE_SHORTAGE || feedbackType == TYPE_DAMAGE) {
                int abnormalQuantity = ddDeliveryFeedbackMapper.sumAbnormalQuantityBySku(batchId, skuId);
                if ((long) abnormalQuantity + quantity > deliverQuantity) {
                    throw new BusinessException("该商品短缺与破损累计数量不能超过应配送数量（应配送"
                            + deliverQuantity + "，已反馈" + abnormalQuantity + "）");
                }
            }
        }

        // 防止完全相同的反馈请求重复生成记录（已由批次行锁串行化）
        int duplicateCount = ddDeliveryFeedbackMapper.countDuplicateFeedback(
                batchId, lockedLeader.getId(), feedbackType, skuId, quantity, content);
        if (duplicateCount > 0) {
            throw new BusinessException("请勿重复提交相同的异常反馈");
        }

        Date now = new Date();
        DdDeliveryFeedback entity = new DdDeliveryFeedback();
        entity.setBatchId(batchId);
        entity.setPickupPointId(lockedPoint.getId());
        entity.setLeaderId(lockedLeader.getId());
        entity.setSkuId(skuId);
        entity.setFeedbackType(feedbackType);
        entity.setQuantity(quantity);
        entity.setContent(content);
        entity.setCreateBy(sysUserId);
        entity.setUpdateBy(sysUserId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        entity.setIsDelete(0);
        int rows = ddDeliveryFeedbackMapper.insert(entity);
        if (rows <= 0 || entity.getId() == null) {
            throw new BusinessException("异常反馈提交失败，请重试");
        }
        log.info("团长提交配送异常反馈, feedbackId={}, batchId={}, pickupPointId={}, leaderId={}, feedbackType={}",
                entity.getId(), batchId, lockedPoint.getId(), lockedLeader.getId(), feedbackType);
        return entity.getId();
    }

    // ==================== 反馈记录列表与详情 ====================

    @Override
    public List<LeaderFeedbackListVo> selectFeedbackList(Long leaderId, LeaderFeedbackQuery query) {
        if (leaderId == null) {
            throw new BusinessException("未获取到团长信息");
        }
        LeaderFeedbackQuery condition = normalizeQuery(query);
        List<LeaderFeedbackListVo> list = ddDeliveryFeedbackMapper.selectLeaderFeedbackList(leaderId, condition);
        if (list == null) {
            return new ArrayList<>();
        }
        if (list.isEmpty()) {
            // 保留 PageHelper 原始分页对象（Page 为 List 子类，携带 total），避免空页丢失总记录数
            return list;
        }
        // 批量加载本页涉及批次的商品快照，避免 N+1
        Map<String, FeedbackSkuSnapshotRow> snapshotMap = loadSnapshotsForList(list);
        for (LeaderFeedbackListVo vo : list) {
            if (vo.getSkuId() == null) {
                continue;
            }
            FeedbackSkuSnapshotRow snapshot = snapshotMap.get(snapshotKey(vo.getBatchId(), vo.getSkuId()));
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
    public LeaderFeedbackDetailVo selectFeedbackDetail(Long sysUserId, Long feedbackId) {
        if (feedbackId == null) {
            throw new BusinessException("反馈记录ID不能为空");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        LeaderFeedbackDetailVo detail = ddDeliveryFeedbackMapper.selectLeaderFeedbackDetail(feedbackId, leader.getId());
        if (detail == null) {
            throw new BusinessException("反馈记录不存在或无权查看");
        }
        fillDetailSku(detail.getBatchId(), detail.getSkuId(), detail.getFeedbackType(), detail);
        return detail;
    }

    // ==================== 内部方法 ====================

    private void fillDetailSku(Long batchId, Long skuId, Integer feedbackType, LeaderFeedbackDetailVo detail) {
        if (skuId == null) {
            detail.setAbnormalQuantity(0);
            return;
        }
        Map<Long, FeedbackSkuSnapshotRow> skuMap = loadBatchSkuSnapshotMap(batchId);
        FeedbackSkuSnapshotRow snapshot = skuMap.get(skuId);
        if (snapshot != null) {
            detail.setSpuName(snapshot.getSpuName());
            detail.setSkuName(snapshot.getSkuName());
            detail.setSpecText(snapshot.getSpecText());
            detail.setUnitName(snapshot.getUnitName());
            detail.setImageUrl(snapshot.getImageUrl());
            detail.setDeliverQuantity(snapshot.getDeliverQuantity());
        }
        detail.setAbnormalQuantity(ddDeliveryFeedbackMapper.sumAbnormalQuantityBySku(batchId, skuId));
    }

    private List<FeedbackSkuSummaryVo> buildSkuSummary(Long batchId) {
        List<FeedbackSkuSnapshotRow> snapshots = ddDeliveryBatchMapper.selectFeedbackSkuSnapshots(Collections.singletonList(batchId));
        Map<Long, Integer> abnormalMap = new HashMap<>();
        List<FeedbackAbnormalSkuRow> abnormalRows = ddDeliveryFeedbackMapper.selectAbnormalQuantityBySku(batchId);
        if (abnormalRows != null) {
            for (FeedbackAbnormalSkuRow row : abnormalRows) {
                if (row.getSkuId() != null) {
                    abnormalMap.put(row.getSkuId(), row.getQuantity() == null ? 0 : row.getQuantity());
                }
            }
        }
        List<FeedbackSkuSummaryVo> result = new ArrayList<>();
        if (snapshots == null) {
            return result;
        }
        for (FeedbackSkuSnapshotRow snapshot : snapshots) {
            FeedbackSkuSummaryVo vo = new FeedbackSkuSummaryVo();
            vo.setSkuId(snapshot.getSkuId());
            vo.setSpuId(snapshot.getSpuId());
            vo.setSpuName(snapshot.getSpuName());
            vo.setSkuName(snapshot.getSkuName());
            vo.setSpecText(snapshot.getSpecText());
            vo.setUnitName(snapshot.getUnitName());
            vo.setImageUrl(snapshot.getImageUrl());
            int deliver = snapshot.getDeliverQuantity() == null ? 0 : snapshot.getDeliverQuantity();
            int abnormal = snapshot.getSkuId() == null ? 0 : abnormalMap.getOrDefault(snapshot.getSkuId(), 0);
            vo.setDeliverQuantity(deliver);
            vo.setAbnormalQuantity(abnormal);
            vo.setAvailableQuantity(Math.max(0, deliver - abnormal));
            result.add(vo);
        }
        return result;
    }

    private Map<Long, FeedbackSkuSnapshotRow> loadBatchSkuSnapshotMap(Long batchId) {
        Map<Long, FeedbackSkuSnapshotRow> map = new HashMap<>();
        List<FeedbackSkuSnapshotRow> rows = ddDeliveryBatchMapper.selectFeedbackSkuSnapshots(Collections.singletonList(batchId));
        if (rows != null) {
            for (FeedbackSkuSnapshotRow row : rows) {
                if (row.getSkuId() != null) {
                    map.put(row.getSkuId(), row);
                }
            }
        }
        return map;
    }

    private Map<String, FeedbackSkuSnapshotRow> loadSnapshotsForList(List<LeaderFeedbackListVo> list) {
        Set<Long> batchIds = new HashSet<>();
        for (LeaderFeedbackListVo vo : list) {
            if (vo.getBatchId() != null && vo.getSkuId() != null) {
                batchIds.add(vo.getBatchId());
            }
        }
        Map<String, FeedbackSkuSnapshotRow> map = new HashMap<>();
        if (batchIds.isEmpty()) {
            return map;
        }
        List<FeedbackSkuSnapshotRow> rows = ddDeliveryBatchMapper.selectFeedbackSkuSnapshots(new ArrayList<>(batchIds));
        if (rows != null) {
            for (FeedbackSkuSnapshotRow row : rows) {
                map.put(snapshotKey(row.getBatchId(), row.getSkuId()), row);
            }
        }
        return map;
    }

    private String snapshotKey(Long batchId, Long skuId) {
        return batchId + "|" + skuId;
    }

    private boolean isFeedbackAllowedStatus(Integer status) {
        return Objects.equals(status, OrderConstants.BATCH_STATUS_DELIVERING)
                || Objects.equals(status, OrderConstants.BATCH_STATUS_RECEIVED);
    }

    private boolean isValidFeedbackType(Integer feedbackType) {
        return feedbackType != null
                && (feedbackType == TYPE_SHORTAGE || feedbackType == TYPE_DAMAGE || feedbackType == TYPE_OTHER);
    }

    private LeaderFeedbackQuery normalizeQuery(LeaderFeedbackQuery query) {
        LeaderFeedbackQuery condition = query == null ? new LeaderFeedbackQuery() : query;
        if (condition.getFeedbackType() != null && !isValidFeedbackType(condition.getFeedbackType())) {
            throw new BusinessException("异常类型筛选不合法");
        }
        String feedbackDate = condition.getFeedbackDate() == null ? null : condition.getFeedbackDate().trim();
        if (!StringUtils.hasText(feedbackDate)) {
            condition.setFeedbackDate(null);
        } else {
            if (!feedbackDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
                throw new BusinessException("反馈日期格式不正确，应为yyyy-MM-dd");
            }
            try {
                LocalDate.parse(feedbackDate, DATE_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new BusinessException("反馈日期不是有效日期");
            }
            condition.setFeedbackDate(feedbackDate);
        }
        return condition;
    }

    private String buildFullAddress(DdPickupPoint point) {
        if (point == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (point.getProvince() != null) {
            sb.append(point.getProvince());
        }
        if (point.getCity() != null) {
            sb.append(point.getCity());
        }
        if (point.getDistrict() != null) {
            sb.append(point.getDistrict());
        }
        if (point.getAddress() != null) {
            sb.append(point.getAddress());
        }
        return sb.toString();
    }

    private String formatPickupDate(Date date) {
        if (date == null) {
            return null;
        }
        LocalDate localDate;
        if (date instanceof java.sql.Date) {
            localDate = ((java.sql.Date) date).toLocalDate();
        } else {
            localDate = date.toInstant().atZone(OrderConstants.CHINA_ZONE).toLocalDate();
        }
        return localDate.format(DATE_FORMATTER);
    }
}
