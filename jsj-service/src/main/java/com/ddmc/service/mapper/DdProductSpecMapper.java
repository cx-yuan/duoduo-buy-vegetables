package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductSpec;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 商品销售规格表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductSpecMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductSpecMapper extends BaseMapper<DdProductSpec> {

    /**
     * 物理删除规格（规格由商品聚合统一维护，移除规格时需释放 (spu_id, spec_name) 唯一约束）
     */
    int deletePhysicallyById(@Param("specId") Long specId);

}
