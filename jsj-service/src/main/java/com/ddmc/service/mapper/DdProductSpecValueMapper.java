package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductSpecValue;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 商品销售规格值表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductSpecValueMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductSpecValueMapper extends BaseMapper<DdProductSpecValue> {

    /**
     * 物理删除规格值（规格值由商品聚合统一维护，移除时需释放 (spec_id, value_name) 唯一约束）
     */
    int deletePhysicallyById(@Param("valueId") Long valueId);

    /**
     * 物理删除某规格下的全部规格值
     */
    int deletePhysicallyBySpecId(@Param("specId") Long specId);

}
