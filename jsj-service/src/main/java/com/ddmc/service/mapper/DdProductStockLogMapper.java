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

}
