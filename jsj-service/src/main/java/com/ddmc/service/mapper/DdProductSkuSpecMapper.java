package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductSkuSpec;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * SKU销售规格值关联表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductSkuSpecMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductSkuSpecMapper extends BaseMapper<DdProductSkuSpec> {

    /**
     * 物理删除某SKU的规格关联（SKU规格关系为聚合内纯关联数据，重建前需彻底清理以避开逻辑删除与唯一索引冲突）
     */
    int deletePhysicallyBySkuId(@Param("skuId") Long skuId);

    /**
     * 物理删除某规格的关联
     */
    int deletePhysicallyBySpecId(@Param("specId") Long specId);

    /**
     * 物理删除某规格值的关联
     */
    int deletePhysicallyBySpecValueId(@Param("specValueId") Long specValueId);

}
