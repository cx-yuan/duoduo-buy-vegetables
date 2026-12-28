package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.request.mall.MallProductListReq;
import com.ddmc.service.dto.mall.MallCategoryVo;
import com.ddmc.service.dto.mall.MallHomeVo;
import com.ddmc.service.dto.mall.MallNoticeDetailVo;
import com.ddmc.service.dto.mall.MallNoticeListVo;
import com.ddmc.service.dto.mall.MallProductDetailVo;
import com.ddmc.service.dto.mall.MallProductPageVo;
import com.ddmc.service.dto.mall.MallProductQuery;
import com.ddmc.service.service.IMallQueryService;
import com.ddmc.common.utils.html.HtmlSanitizer;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 消费者端商城只读接口（C03 首页 / C04 分类与搜索 / C05 商品详情 / 商城公告）
 *
 * <p>默认鉴权拦截（需登录），仅提供本阶段必要的只读接口，不开放任何写操作；
 * 所有数据均来自真实业务表，已下架/停用/删除数据不返回。</p>
 */
@RestController
@RequestMapping("/api/mall")
public class MallController {

    @Resource
    private IMallQueryService mallQueryService;

    /**
     * 商城首页数据：轮播图、公告、分类树、推荐商品
     */
    @GetMapping("/home")
    public Result<MallHomeVo> home() {
        return Result.ok(mallQueryService.selectHome());
    }

    /**
     * 商品分类树（启用且上级分类均有效）
     */
    @GetMapping("/category/tree")
    public Result<List<MallCategoryVo>> categoryTree() {
        return Result.ok(mallQueryService.selectCategoryTree());
    }

    /**
     * 商品分页列表：分类浏览、关键词搜索（商品名称/副标题）、价格排序
     */
    @GetMapping("/product/list")
    public Result<MallProductPageVo> productList(MallProductListReq req) {
        MallProductQuery query = new MallProductQuery();
        if (req != null) {
            query.setCategoryId(req.getCategoryId());
            query.setKeyword(req.getKeyword());
            query.setSortType(req.getSortType());
            query.setPageNum(req.getPageNum());
            query.setPageSize(req.getPageSize());
        }
        return Result.ok(mallQueryService.selectProductPage(query));
    }

    /**
     * 商品详情（含规格、SKU、真实库存、图片、评价；已下架或分类失效时返回业务错误）
     */
    @GetMapping("/product/{id}")
    public Result<MallProductDetailVo> productDetail(@PathVariable("id") Long id) {
        MallProductDetailVo detail = mallQueryService.selectProductDetail(id);
        // 富文本详情输出前统一净化（Jsoup 白名单，与后台保存逻辑一致）
        detail.setDetailContent(HtmlSanitizer.cleanRichText(detail.getDetailContent()));
        return Result.ok(detail);
    }

    /**
     * 已启用的商城公告列表（仅商城公告类型，最新在前）
     */
    @GetMapping("/notice/list")
    public Result<List<MallNoticeListVo>> noticeList() {
        return Result.ok(mallQueryService.selectNoticeList());
    }

    /**
     * 商城公告详情（仅已启用的商城公告可访问）
     */
    @GetMapping("/notice/{id}")
    public Result<MallNoticeDetailVo> noticeDetail(@PathVariable("id") Long id) {
        MallNoticeDetailVo detail = mallQueryService.selectNoticeDetail(id);
        detail.setNoticeContent(HtmlSanitizer.cleanRichText(detail.getNoticeContent()));
        return Result.ok(detail);
    }
}
