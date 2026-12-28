package com.ddmc.service.mapper;


import com.ddmc.service.model.DdProductCategory;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 商品分类表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductCategoryMapper.xml</p>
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
    int countByCodeIgnoreDelete(@Param("categoryCode") String categoryCode, @Param("excludeId") Long excludeId);

    /**
     * 统计同级分类名称占用数量（包含已逻辑删除的数据，用于识别表唯一约束冲突）
     *
     * @param parentId     父分类ID
     * @param categoryName 分类名称
     * @param excludeId    需要排除的分类ID（修改时传自身ID，新增传 null）
     */
    int countByParentAndNameIgnoreDelete(@Param("parentId") Long parentId,
                                         @Param("categoryName") String categoryName,
                                         @Param("excludeId") Long excludeId);

    /**
     * 加行锁读取分类（分类启停/编辑/删除与下单分类可用性校验统一锁定分类行）
     */
    DdProductCategory lockById(@Param("id") Long id);

}
