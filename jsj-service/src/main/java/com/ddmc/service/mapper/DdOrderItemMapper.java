package com.ddmc.service.mapper;


import com.ddmc.service.model.DdOrderItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 订单明细表 Mapper（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdOrderItemMapper extends BaseMapper<DdOrderItem> {

    /**
     * 统计SKU在待支付未支付订单中占用的可返还库存数量（取消订单时需返还，库存增长操作需预留容量）
     */
    long sumPendingUnpaidQuantityBySkuId(@Param("skuId") Long skuId);

}
