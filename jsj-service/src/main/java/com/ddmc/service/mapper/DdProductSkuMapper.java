package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductSku;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 商品SKU表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductSkuMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductSkuMapper extends BaseMapper<DdProductSku> {

    /**
     * 统计SKU编码占用数量（包含已逻辑删除的数据，用于识别表唯一约束冲突）
     */
    int countBySkuCodeIgnoreDelete(@Param("skuCode") String skuCode, @Param("excludeId") Long excludeId);

    /**
     * 统计条码占用数量（包含已逻辑删除的数据）
     */
    int countByBarcodeIgnoreDelete(@Param("barcode") String barcode, @Param("excludeId") Long excludeId);

    /**
     * 统计SKU被业务数据引用的数量（订单明细 / 购物车 / 库存 / 库存流水 / 商品评价）
     */
    long countBusinessRefs(@Param("skuId") Long skuId);

    /**
     * 物理删除SKU（仅用于无任何业务引用的SKU，释放 sku_code / barcode / (spu_id, spec_key) 唯一约束）
     */
    int deletePhysicallyById(@Param("skuId") Long skuId);

    /**
     * 加行锁读取SKU（SELECT ... FOR UPDATE），用于库存变动与商品编辑串行化，读取最新已提交数据
     */
    DdProductSku lockById(@Param("skuId") Long skuId);

}
