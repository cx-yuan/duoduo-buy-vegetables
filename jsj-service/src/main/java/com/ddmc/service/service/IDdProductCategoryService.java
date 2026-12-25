package com.ddmc.service.service;


import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.dto.DdProductCategoryDto;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;


/**
 * 商品分类表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductCategoryService extends IService<DdProductCategory> {

    /**
     * 新增或更新分类（包含完整业务校验），返回主键 ID
     */
    Long addOrUpdate(DdProductCategoryDto ddProductCategoryDto);

    /**
     * 查询分类列表（支持分类名称模糊查询、状态过滤），按排序值升序返回
     */
    List<DdProductCategory> selectCategoryList(DdProductCategory query);

    /**
     * 查询可作为父分类的分类列表（排除自身及其下级分类，避免循环关联）
     *
     * @param id 当前分类ID，新增时可为 null
     */
    List<DdProductCategory> selectParentCandidateList(Long id);

    /**
     * 查询分类详情，不存在时抛出业务异常
     */
    DdProductCategory selectCategoryDetail(Long id);

    /**
     * 启用/停用分类（校验上下级关系及关联商品状态）
     *
     * @param operatorId 操作人ID，可为 null
     */
    boolean changeStatus(Long id, Integer status, Long operatorId);

    /**
     * 逻辑删除分类（存在未删除子分类或关联商品时不允许删除）
     *
     * @param operatorId 操作人ID，可为 null
     */
    boolean deleteCategory(Long id, Long operatorId);
}
