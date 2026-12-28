package com.ddmc.service.mapper;


import com.ddmc.service.model.DdDeliveryBatchOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 配送批次订单关联表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdDeliveryBatchOrderMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdDeliveryBatchOrderMapper extends BaseMapper<DdDeliveryBatchOrder> {

    /**
     * 查询批次关联的有效订单关系
     */
    List<DdDeliveryBatchOrder> selectByBatchId(@Param("batchId") Long batchId);

    /**
     * 统计订单已被分配批次的数量（包含逻辑删除记录，与 uk_delivery_order 唯一索引语义一致）
     */
    long countByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 查询订单所属配送批次ID（核销查询时获取所属批次用于展示SKU配送异常提醒）
     */
    Long selectBatchIdByOrderId(@Param("orderId") Long orderId);

    /**
     * 批量查询订单所属配送批次信息（退款执行前判断批次是否确认收货）
     */
    List<com.ddmc.service.dto.refund.OrderBatchInfoRow> selectOrderBatchInfos(@Param("orderIds") List<Long> orderIds);

}
