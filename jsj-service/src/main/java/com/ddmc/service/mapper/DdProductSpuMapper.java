package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductSpu;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;


/**
 * 商品SPU表 Mapper（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductSpuMapper extends BaseMapper<DdProductSpu> {

    /**
     * 统计分类下未删除的商品数量
     */
    @Select("SELECT COUNT(1) FROM dd_product_spu WHERE category_id = #{categoryId} AND is_delete = 0")
    long countByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 统计分类下已上架（publish_status = 1）的未删除商品数量
     */
    @Select("SELECT COUNT(1) FROM dd_product_spu WHERE category_id = #{categoryId} AND is_delete = 0 AND publish_status = 1")
    long countOnlineByCategoryId(@Param("categoryId") Long categoryId);

}
