package com.ddmc.service.service;

import com.ddmc.service.dto.mall.MallCategoryVo;
import com.ddmc.service.dto.mall.MallHomeVo;
import com.ddmc.service.dto.mall.MallNoticeDetailVo;
import com.ddmc.service.dto.mall.MallNoticeListVo;
import com.ddmc.service.dto.mall.MallProductCardVo;
import com.ddmc.service.dto.mall.MallProductDetailVo;
import com.ddmc.service.dto.mall.MallProductPageVo;
import com.ddmc.service.dto.mall.MallProductQuery;
import com.ddmc.service.dto.mall.MallReviewPageVo;

import java.util.List;

/**
 * 消费者端商城只读查询服务（C03 首页 / C04 分类与搜索 / C05 商品详情 / 商城公告）
 *
 * <p>所有商品查询统一约束：SPU 未删除且已上架、所属分类及其上级分类均启用、SKU 未删除且启用；
 * 价格来自启用 SKU 的 sale_price_cent，库存以 dd_product_stock.stock_quantity 为准；
 * 评价仅读取未删除且展示状态为显示的真实记录。</p>
 */
public interface IMallQueryService {

    /**
     * 商城首页聚合数据（轮播图、公告、分类树、推荐商品）
     */
    MallHomeVo selectHome();

    /**
     * 商品分类树（仅启用且上级分类均有效的分类）
     */
    List<MallCategoryVo> selectCategoryTree();

    /**
     * 商品分页列表（分类浏览 / 关键词搜索 / 价格排序）
     */
    MallProductPageVo selectProductPage(MallProductQuery query);

    /**
     * 商品详情（已下架、分类失效或不存在时抛出业务异常）
     */
    MallProductDetailVo selectProductDetail(Long spuId);

    /**
     * 商品公开评价分页（仅未删除且展示状态为显示的评价；昵称脱敏，不暴露用户ID/手机号/订单信息）
     */
    MallReviewPageVo selectPublicReviews(Long spuId, Integer pageNum, Integer pageSize);

    /**
     * 已启用的商城公告列表（最新在前）
     */
    List<MallNoticeListVo> selectNoticeList();

    /**
     * 商城公告详情（非商城公告、已关闭或不存在时抛出业务异常）
     */
    MallNoticeDetailVo selectNoticeDetail(Long noticeId);
}
