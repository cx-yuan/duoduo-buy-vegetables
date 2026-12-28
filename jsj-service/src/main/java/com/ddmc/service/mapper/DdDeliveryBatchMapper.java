package com.ddmc.service.mapper;


import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.DeliveryBatchOrderVo;
import com.ddmc.service.dto.delivery.DeliveryBatchQuery;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupVo;
import com.ddmc.service.dto.delivery.DeliveryPendingOrderVo;
import com.ddmc.service.dto.delivery.DeliveryPendingQuery;
import com.ddmc.service.dto.delivery.DeliverySkuSummaryVo;
import com.ddmc.service.dto.delivery.LeaderDeliveryBatchQuery;
import com.ddmc.service.model.DdDeliveryBatch;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 配送批次表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdDeliveryBatchMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdDeliveryBatchMapper extends BaseMapper<DdDeliveryBatch> {

    /**
     * 加行锁读取配送批次（发货/收货互斥使用）
     */
    DdDeliveryBatch lockBatchById(@Param("id") Long id);

    /**
     * 待配送订单汇总分组（已支付待配送且未分配批次的订单，按自提点+提货日期分组）
     */
    List<DeliveryPendingGroupVo> selectPendingGroups(@Param("query") DeliveryPendingQuery query);

    /**
     * 按当前页分组批量汇总商品配送明细（按SKU聚合订单明细快照）
     */
    List<DeliverySkuSummaryVo> selectPendingSkuSummaryForGroups(@Param("groups") List<DeliveryPendingGroupVo> groups);

    /**
     * 单个待配送分组的商品配送明细（按SKU聚合订单明细快照）
     */
    List<DeliverySkuSummaryVo> selectPendingSkuSummaryForGroup(@Param("pickupPointId") Long pickupPointId,
                                                               @Param("pickupDate") String pickupDate);

    /**
     * 待配送分组下的具体订单
     */
    List<DeliveryPendingOrderVo> selectPendingGroupOrders(@Param("pickupPointId") Long pickupPointId,
                                                          @Param("pickupDate") String pickupDate);

    /**
     * 管理员配送批次列表（编号/自提点/提货日期/状态筛选）
     */
    List<DeliveryBatchListVo> selectBatchList(@Param("query") DeliveryBatchQuery query);

    /**
     * 团长端配送批次列表（仅本人所属自提点）
     */
    List<DeliveryBatchListVo> selectLeaderBatchList(@Param("leaderId") Long leaderId,
                                                    @Param("query") LeaderDeliveryBatchQuery query);

    /**
     * 管理员配送批次详情（批次+自提点及负责人信息）
     */
    DeliveryBatchDetailVo selectBatchDetail(@Param("batchId") Long batchId);

    /**
     * 团长端配送批次详情（校验批次所属自提点负责人为当前团长）
     */
    DeliveryBatchDetailVo selectLeaderBatchDetail(@Param("batchId") Long batchId,
                                                  @Param("leaderId") Long leaderId);

    /**
     * 批次商品汇总清单（按SKU聚合订单明细快照）
     */
    List<DeliverySkuSummaryVo> selectBatchSkuSummary(@Param("batchId") Long batchId);

    /**
     * 批次关联订单清单
     */
    List<DeliveryBatchOrderVo> selectBatchOrders(@Param("batchId") Long batchId);

    /**
     * 批量查询批次商品快照汇总（异常反馈校验与展示用，基于订单明细历史快照）
     */
    List<com.ddmc.service.dto.feedback.FeedbackSkuSnapshotRow> selectFeedbackSkuSnapshots(@Param("batchIds") List<Long> batchIds);

}
