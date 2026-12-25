package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductImage;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 商品图片表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductImageMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductImageMapper extends BaseMapper<DdProductImage> {

    /**
     * 物理删除某SKU的图片（仅用于SKU被物理删除时的清理）
     */
    int deletePhysicallyBySkuId(@Param("skuId") Long skuId);

}
