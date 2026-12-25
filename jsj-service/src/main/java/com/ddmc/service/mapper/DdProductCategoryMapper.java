package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductCategory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;


/**
 * 商品分类表 Mapper（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductCategoryMapper extends BaseMapper<DdProductCategory> {

    /**
     * 统计分类编码占用数量（包含已逻辑删除的数据，用于识别表唯一约束冲突）
     *
     * @param categoryCode 分类编码
     * @param excludeId    需要排除的分类ID（修改时传自身ID，新增传 null）
     */
    @Select("SELECT COUNT(1) FROM dd_product_category WHERE category_code = #{categoryCode} "
            + "AND (#{excludeId,jdbcType=BIGINT} IS NULL OR id <> #{excludeId,jdbcType=BIGINT})")
    int countByCodeIgnoreDelete(@Param("categoryCode") String categoryCode, @Param("excludeId") Long excludeId);

    /**
     * 统计同级分类名称占用数量（包含已逻辑删除的数据，用于识别表唯一约束冲突）
     *
     * @param parentId     父分类ID
     * @param categoryName 分类名称
     * @param excludeId    需要排除的分类ID（修改时传自身ID，新增传 null）
     */
    @Select("SELECT COUNT(1) FROM dd_product_category WHERE parent_id = #{parentId} AND category_name = #{categoryName} "
            + "AND (#{excludeId,jdbcType=BIGINT} IS NULL OR id <> #{excludeId,jdbcType=BIGINT})")
    int countByParentAndNameIgnoreDelete(@Param("parentId") Long parentId,
                                         @Param("categoryName") String categoryName,
                                         @Param("excludeId") Long excludeId);

}
