package com.ddmc.service.mapper;


import com.ddmc.service.dto.stock.StockLogListVo;
import com.ddmc.service.dto.stock.StockLogQuery;
import com.ddmc.service.model.DdProductStockLog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 库存变动流水表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductStockLogMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductStockLogMapper extends BaseMapper<DdProductStockLog> {

    /**
     * 库存流水列表查询（只读），分页由 PageHelper 在管理端控制
     */
    List<StockLogListVo> selectStockLogList(@Param("query") StockLogQuery query);

    /**
     * 统计订单指定退款单号的退款返还流水数量（类型6，用于重复退款请求返回真实历史库存返还结果）
     */
    int countRefundReturnLog(@Param("orderId") Long orderId, @Param("refundNo") String refundNo);

}
