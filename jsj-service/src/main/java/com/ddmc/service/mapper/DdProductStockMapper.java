package com.ddmc.service.mapper;


import com.ddmc.service.dto.stock.StockListQuery;
import com.ddmc.service.dto.stock.StockListVo;
import com.ddmc.service.model.DdProductStock;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 商品库存表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductStockMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductStockMapper extends BaseMapper<DdProductStock> {

    /**
     * 加行锁读取SKU对应的库存记录（SELECT ... FOR UPDATE），用于库存变动串行化与读取最新库存
     */
    DdProductStock lockBySkuId(@Param("skuId") Long skuId);

    /**
     * 库存列表查询（以SKU为主，左关联库存记录；未初始化库存的SKU同样返回），分页由 PageHelper 在管理端控制
     */
    List<StockListVo> selectStockList(@Param("query") StockListQuery query);

}
