package com.ddmc.service.service;

import com.ddmc.service.dto.product.ProductDetailVo;
import com.ddmc.service.dto.product.ProductListQuery;
import com.ddmc.service.dto.product.ProductListVo;
import com.ddmc.service.dto.product.ProductSaveCommand;

import java.util.List;

/**
 * 商品管理聚合服务（SPU / 规格 / 规格值 / SKU / SKU规格关联 / 图片 统一维护）
 */
public interface IDdProductService {

    /**
     * 预处理商品列表查询条件：解析所选分类及其所有下级分类ID。
     * <p>该方法内部会执行分类查询，必须在开启分页（PageHelper.startPage）之前调用，
     * 否则分页会作用在分类查询上导致商品列表分页与总数错误。</p>
     */
    void prepareQuery(ProductListQuery query);

    /**
     * 解析所选分类及其所有下级分类ID（供商品、库存等列表查询复用；内部执行分类查询，必须在开启分页前调用）
     */
    List<Long> resolveCategoryIds(Long categoryId);

    /**
     * 查询商品列表（仅执行商品列表 SQL，分页由调用方在 prepareQuery 之后开启）
     */
    List<ProductListVo> selectProductList(ProductListQuery query);

    /**
     * 查询商品详情（只读）
     */
    ProductDetailVo selectProductDetail(Long id);

    /**
     * 新增或编辑商品（统一事务），返回商品ID
     */
    Long saveProduct(ProductSaveCommand command);

    /**
     * 上架/下架商品（上架前校验分类、SKU、售价、规格关系、展示图）
     *
     * @param publishStatus 1已上架，2已下架
     */
    boolean changePublishStatus(Long id, Integer publishStatus, Long operatorId);

    /**
     * 设置/取消商品推荐
     *
     * @param isRecommend 0否，1是
     */
    boolean changeRecommend(Long id, Integer isRecommend, Long operatorId);
}
