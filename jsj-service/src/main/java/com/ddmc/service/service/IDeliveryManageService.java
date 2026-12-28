package com.ddmc.service.service;

import com.ddmc.service.dto.delivery.DeliveryBatchCreateCommand;
import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.DeliveryBatchQuery;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupDetailVo;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupVo;
import com.ddmc.service.dto.delivery.DeliveryPendingQuery;

import java.util.List;

/**
 * 后台配送管理服务（A11：待配送订单汇总、创建配送批次、批次管理、确认发货）
 *
 * <p>状态流转：批次 0待配送 -> 1配送中（确认发货）；关联订单 1待配送 -> 2配送中。
 * 不提供批次拆分、合并、删除、任意调整关联订单等额外功能。</p>
 */
public interface IDeliveryManageService {

    /**
     * 待配送订单汇总分组（已支付待配送且未分配批次的订单，按自提点+提货日期分组，含SKU商品明细）
     */
    List<DeliveryPendingGroupVo> selectPendingGroups(DeliveryPendingQuery query);

    /**
     * 待配送分组详情（SKU汇总 + 具体订单清单）
     */
    DeliveryPendingGroupDetailVo selectPendingGroupDetail(Long pickupPointId, String pickupDate);

    /**
     * 创建配送批次（同一自提点、同一提货日期；批次与订单关联同事务）
     *
     * @return 新批次ID
     */
    Long createBatch(DeliveryBatchCreateCommand command);

    /**
     * 配送批次列表（编号/自提点/提货日期/状态筛选）
     */
    List<DeliveryBatchListVo> selectBatchList(DeliveryBatchQuery query);

    /**
     * 配送批次详情（基础信息、自提点及负责人、商品汇总、关联订单、进度时间）
     */
    DeliveryBatchDetailVo selectBatchDetail(Long batchId);

    /**
     * 确认发货（批次 0->1，关联订单 1->2，同一事务；重复发货幂等不覆盖原发货时间）
     */
    boolean dispatchBatch(Long batchId, Long operatorId);
}
