package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.mall.MallCategoryVo;
import com.ddmc.service.dto.mall.MallHomeVo;
import com.ddmc.service.dto.mall.MallNoticeDetailVo;
import com.ddmc.service.dto.mall.MallNoticeListVo;
import com.ddmc.service.dto.mall.MallProductCardVo;
import com.ddmc.service.dto.mall.MallProductDetailVo;
import com.ddmc.service.dto.mall.MallProductPageVo;
import com.ddmc.service.dto.mall.MallProductQuery;
import com.ddmc.service.dto.mall.MallReviewPageVo;
import com.ddmc.service.dto.mall.MallReviewSummaryVo;
import com.ddmc.service.dto.mall.MallReviewVo;
import com.ddmc.service.mapper.DdProductReviewMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.mapper.MallNoticeMapper;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.service.IDdBannerManageService;
import com.ddmc.service.service.IDdProductImageService;
import com.ddmc.service.service.IDdProductSkuService;
import com.ddmc.service.service.IDdProductSkuSpecService;
import com.ddmc.service.service.IDdProductSpecService;
import com.ddmc.service.service.IDdProductSpecValueService;
import com.ddmc.service.service.IDdProductSpuService;
import com.ddmc.service.service.IDdProductStockService;
import com.ddmc.service.service.IMallQueryService;
import com.ddmc.service.support.MallCatalogSupport;
import com.ddmc.service.support.MoneySupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 消费者端商城只读查询服务实现（jsj-service）
 *
 * <p>分类有效性在服务层基于分类树统一计算（启用且所有上级均启用），
 * 商品查询按有效分类ID集合过滤，避免 SQL 中递归判断与 N+1 查询。</p>
 */
@Service
@Slf4j
public class MallQueryServiceImpl implements IMallQueryService {

    /** 商品上下架状态：已上架 */
    private static final int PUBLISH_STATUS_ONLINE = 1;
    /** SKU状态：启用 */
    private static final int SKU_STATUS_ENABLED = 1;
    /** 分类状态：启用 */
    private static final int CATEGORY_STATUS_ENABLED = 1;
    /** 图片类型：展示图 */
    private static final int IMAGE_TYPE_DISPLAY = 1;
    /** 图片类型：详情图 */
    private static final int IMAGE_TYPE_DETAIL = 2;
    /** 无规格商品默认组合文本 */
    private static final String DEFAULT_SPEC_TEXT = "默认";
    /** 首页公告展示条数 */
    private static final int HOME_NOTICE_LIMIT = 5;
    /** 首页推荐商品条数 */
    private static final int HOME_RECOMMEND_LIMIT = 10;
    /** 商品详情评价展示条数 */
    private static final int DETAIL_REVIEW_LIMIT = 20;
    /** 分页默认与上限 */
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;
    /** 关键词最大长度 */
    private static final int MAX_KEYWORD_LENGTH = 64;
    /** 无效分类占位ID（保证 IN 查询语法有效且返回空集） */
    private static final Long INVALID_CATEGORY_ID = -1L;

    @Resource
    private IDdBannerManageService bannerManageService;
    @Resource
    private MallNoticeMapper mallNoticeMapper;
    @Resource
    private DdProductSpuMapper ddProductSpuMapper;
    @Resource
    private DdProductReviewMapper ddProductReviewMapper;
    @Resource
    private IDdProductSpuService ddProductSpuService;
    @Resource
    private IDdProductSpecService ddProductSpecService;
    @Resource
    private IDdProductSpecValueService ddProductSpecValueService;
    @Resource
    private IDdProductSkuService ddProductSkuService;
    @Resource
    private IDdProductSkuSpecService ddProductSkuSpecService;
    @Resource
    private IDdProductImageService ddProductImageService;
    @Resource
    private IDdProductStockService ddProductStockService;
    @Resource
    private MallCatalogSupport mallCatalogSupport;

    // ==================== C03 首页 ====================

    @Override
    public MallHomeVo selectHome() {
        MallHomeVo vo = new MallHomeVo();
        vo.setBanners(bannerManageService.selectConsumerBanners());
        vo.setNotices(selectNoticeListWithLimit(HOME_NOTICE_LIMIT));

        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        vo.setCategories(mallCatalogSupport.buildCategoryTree(validCategories));
        vo.setRecommendProducts(queryRecommendProducts(validCategories, HOME_RECOMMEND_LIMIT));
        return vo;
    }

    // ==================== C04 分类与搜索 ====================

    @Override
    public List<MallCategoryVo> selectCategoryTree() {
        return mallCatalogSupport.buildCategoryTree(mallCatalogSupport.loadValidCategories());
    }

    @Override
    public MallProductPageVo selectProductPage(MallProductQuery query) {
        MallProductQuery q = query == null ? new MallProductQuery() : query;
        int pageNum = q.getPageNum() == null || q.getPageNum() < 1 ? 1 : q.getPageNum();
        int pageSize = q.getPageSize() == null || q.getPageSize() < 1 ? DEFAULT_PAGE_SIZE : q.getPageSize();
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }
        String keyword = normalizeText(q.getKeyword());
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        String sortType = normalizeText(q.getSortType());
        if (!"priceAsc".equals(sortType) && !"priceDesc".equals(sortType)) {
            sortType = "default";
        }

        // 按分类树计算有效分类ID集合：未指定分类时取全部有效分类；指定分类时取其自身及全部有效下级分类
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        List<Long> categoryIds;
        if (q.getCategoryId() == null) {
            categoryIds = new ArrayList<>(validCategories.keySet());
        } else if (!validCategories.containsKey(q.getCategoryId())) {
            categoryIds = Collections.singletonList(INVALID_CATEGORY_ID);
        } else {
            categoryIds = mallCatalogSupport.collectCategoryAndDescendants(q.getCategoryId(), validCategories);
        }
        if (categoryIds.isEmpty()) {
            categoryIds = Collections.singletonList(INVALID_CATEGORY_ID);
        }

        q.setKeyword(keyword.isEmpty() ? null : keyword);
        q.setSortType(sortType);
        q.setCategoryIds(categoryIds);

        // 使用 MyBatis-Plus 分页，关闭 count SQL 自动优化以兼容含标量子查询与排序别名的列表 SQL
        Page<MallProductCardVo> page = new Page<>(pageNum, pageSize);
        page.setOptimizeCountSql(false);
        IPage<MallProductCardVo> result = ddProductSpuMapper.selectMallProductPage(page, q);

        MallProductPageVo vo = new MallProductPageVo();
        List<MallProductCardVo> records = result == null || result.getRecords() == null
                ? new ArrayList<>() : result.getRecords();
        vo.setList(records);
        long total = result == null ? 0L : result.getTotal();
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setHasMore((long) pageNum * pageSize < total);
        return vo;
    }

    // ==================== C05 商品详情 ====================

    @Override
    public MallProductDetailVo selectProductDetail(Long spuId) {
        if (spuId == null) {
            throw new BusinessException("商品ID不能为空");
        }
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        // 与商城列表、轮播图目标使用同一可见性规则：未删除、已上架、所属分类及上级均有效、存在启用SKU
        if (!mallCatalogSupport.isProductVisible(spuId, validCategories)) {
            throw new BusinessException("商品已下架或不存在");
        }
        DdProductSpu spu = ddProductSpuService.getById(spuId);
        if (spu == null) {
            throw new BusinessException("商品已下架或不存在");
        }

        MallProductDetailVo vo = new MallProductDetailVo();
        vo.setId(spu.getId());
        vo.setCategoryId(spu.getCategoryId());
        vo.setCategoryName(validCategories.get(spu.getCategoryId()).getCategoryName());
        vo.setSpuName(spu.getSpuName());
        vo.setSubtitle(spu.getSubtitle());
        vo.setBrandName(spu.getBrandName());
        vo.setOriginPlace(spu.getOriginPlace());
        vo.setStorageType(spu.getStorageType());
        vo.setStorageDesc(spu.getStorageDesc());
        vo.setDetailContent(spu.getDetailContent());

        // ---------- 规格与规格值 ----------
        List<DdProductSpec> specs = ddProductSpecService.list(Wrappers.<DdProductSpec>lambdaQuery()
                .eq(DdProductSpec::getSpuId, spuId)
                .orderByAsc(DdProductSpec::getSortOrder)
                .orderByAsc(DdProductSpec::getId));
        if (specs == null) {
            specs = new ArrayList<>();
        }
        Map<Long, String> valueNameMap = new HashMap<>();
        if (!specs.isEmpty()) {
            List<Long> specIds = new ArrayList<>();
            for (DdProductSpec spec : specs) {
                specIds.add(spec.getId());
            }
            List<DdProductSpecValue> allValues = ddProductSpecValueService.list(Wrappers.<DdProductSpecValue>lambdaQuery()
                    .in(DdProductSpecValue::getSpecId, specIds)
                    .orderByAsc(DdProductSpecValue::getSortOrder)
                    .orderByAsc(DdProductSpecValue::getId));
            Map<Long, List<DdProductSpecValue>> valuesBySpec = new HashMap<>();
            if (allValues != null) {
                for (DdProductSpecValue value : allValues) {
                    valuesBySpec.computeIfAbsent(value.getSpecId(), key -> new ArrayList<>()).add(value);
                    valueNameMap.put(value.getId(), value.getValueName());
                }
            }
            for (DdProductSpec spec : specs) {
                MallProductDetailVo.SpecVo specVo = new MallProductDetailVo.SpecVo();
                specVo.setId(spec.getId());
                specVo.setSpecName(spec.getSpecName());
                specVo.setSortOrder(spec.getSortOrder());
                for (DdProductSpecValue value : valuesBySpec.getOrDefault(spec.getId(), Collections.emptyList())) {
                    MallProductDetailVo.SpecValueVo valueVo = new MallProductDetailVo.SpecValueVo();
                    valueVo.setId(value.getId());
                    valueVo.setValueName(value.getValueName());
                    valueVo.setSortOrder(value.getSortOrder());
                    specVo.getValues().add(valueVo);
                }
                vo.getSpecs().add(specVo);
            }
        }

        // ---------- SKU、规格关联、库存 ----------
        List<DdProductSku> skus = ddProductSkuService.list(Wrappers.<DdProductSku>lambdaQuery()
                .eq(DdProductSku::getSpuId, spuId)
                .orderByAsc(DdProductSku::getSortOrder)
                .orderByAsc(DdProductSku::getId));
        if (skus == null) {
            skus = new ArrayList<>();
        }
        List<Long> skuIds = new ArrayList<>();
        for (DdProductSku sku : skus) {
            skuIds.add(sku.getId());
        }
        Map<Long, Map<Long, Long>> skuSpecValueMap = new HashMap<>();
        if (!skuIds.isEmpty()) {
            List<DdProductSkuSpec> relations = ddProductSkuSpecService.list(Wrappers.<DdProductSkuSpec>lambdaQuery()
                    .in(DdProductSkuSpec::getSkuId, skuIds));
            if (relations != null) {
                for (DdProductSkuSpec relation : relations) {
                    skuSpecValueMap.computeIfAbsent(relation.getSkuId(), key -> new HashMap<>())
                            .put(relation.getSpecId(), relation.getSpecValueId());
                }
            }
        }
        Map<Long, DdProductStock> stockMap = new HashMap<>();
        if (!skuIds.isEmpty()) {
            List<DdProductStock> stocks = ddProductStockService.list(Wrappers.<DdProductStock>lambdaQuery()
                    .in(DdProductStock::getSkuId, skuIds));
            if (stocks != null) {
                for (DdProductStock stock : stocks) {
                    stockMap.put(stock.getSkuId(), stock);
                }
            }
        }

        // ---------- 图片（SPU公共展示图/详情图 + SKU专属图） ----------
        List<DdProductImage> images = ddProductImageService.list(Wrappers.<DdProductImage>lambdaQuery()
                .eq(DdProductImage::getSpuId, spuId)
                .orderByAsc(DdProductImage::getImageType)
                .orderByAsc(DdProductImage::getSortOrder)
                .orderByAsc(DdProductImage::getId));
        Map<Long, String> skuImageMap = new HashMap<>();
        if (images != null) {
            for (DdProductImage image : images) {
                if (!StringUtils.hasText(image.getImageUrl())) {
                    continue;
                }
                if (image.getSkuId() != null) {
                    if (Objects.equals(image.getImageType(), IMAGE_TYPE_DISPLAY)) {
                        skuImageMap.putIfAbsent(image.getSkuId(), image.getImageUrl());
                    }
                    continue;
                }
                MallProductDetailVo.ImageVo imageVo = new MallProductDetailVo.ImageVo();
                imageVo.setId(image.getId());
                imageVo.setImageUrl(image.getImageUrl());
                imageVo.setAltText(image.getAltText());
                imageVo.setSortOrder(image.getSortOrder());
                if (Objects.equals(image.getImageType(), IMAGE_TYPE_DETAIL)) {
                    vo.getDetailImages().add(imageVo);
                } else {
                    vo.getDisplayImages().add(imageVo);
                }
            }
        }

        // ---------- 组装 SKU 并计算价格区间/单位 ----------
        Long priceMinCent = null;
        Long priceMaxCent = null;
        // 仅当所有启用SKU销售单位一致时才返回统一单位；单位不同则不标注单位，避免价格区间被错误标注为最低价SKU的单位
        Set<String> enabledUnits = new HashSet<>();
        for (DdProductSku sku : skus) {
            if (!Objects.equals(sku.getStatus(), SKU_STATUS_ENABLED)) {
                continue;
            }
            if (sku.getUnitName() != null && !sku.getUnitName().trim().isEmpty()) {
                enabledUnits.add(sku.getUnitName().trim());
            }
            if (sku.getSalePriceCent() == null || MoneySupport.isPriceAbnormal(sku.getSalePriceCent())) {
                continue;
            }
            if (priceMinCent == null || sku.getSalePriceCent() < priceMinCent) {
                priceMinCent = sku.getSalePriceCent();
            }
            if (priceMaxCent == null || sku.getSalePriceCent() > priceMaxCent) {
                priceMaxCent = sku.getSalePriceCent();
            }
        }
        vo.setPriceMinCent(priceMinCent);
        vo.setPriceMaxCent(priceMaxCent);
        vo.setUnitName(enabledUnits.size() == 1 ? enabledUnits.iterator().next() : null);

        for (DdProductSku sku : skus) {
            MallProductDetailVo.SkuVo skuVo = new MallProductDetailVo.SkuVo();
            skuVo.setId(sku.getId());
            skuVo.setSkuName(sku.getSkuName());
            skuVo.setUnitName(sku.getUnitName());
            skuVo.setNetWeightG(sku.getNetWeightG());
            skuVo.setSalePriceCent(sku.getSalePriceCent());
            skuVo.setMarketPriceCent(sku.getMarketPriceCent());
            skuVo.setStatus(sku.getStatus());
            skuVo.setSortOrder(sku.getSortOrder());
            skuVo.setImageUrl(skuImageMap.get(sku.getId()));
            Map<Long, Long> specValueMap = skuSpecValueMap.getOrDefault(sku.getId(), Collections.emptyMap());
            List<String> specTexts = new ArrayList<>();
            for (DdProductSpec spec : specs) {
                Long valueId = specValueMap.get(spec.getId());
                if (valueId != null) {
                    skuVo.getSpecValueIds().add(valueId);
                    String valueName = valueNameMap.get(valueId);
                    if (valueName != null) {
                        specTexts.add(valueName);
                    }
                }
            }
            skuVo.setSpecText(specTexts.isEmpty() ? DEFAULT_SPEC_TEXT : String.join(" / ", specTexts));

            DdProductStock stock = stockMap.get(sku.getId());
            boolean stockInitialized = stock != null && stock.getStockQuantity() != null;
            int stockQuantity = stockInitialized ? stock.getStockQuantity() : 0;
            boolean enabled = Objects.equals(sku.getStatus(), SKU_STATUS_ENABLED);
            // 异常售价（负数/超过业务上限/为空）与购物车、订单确认保持同一可购买判断：不可购买
            boolean priceValid = sku.getSalePriceCent() != null && !MoneySupport.isPriceAbnormal(sku.getSalePriceCent());
            boolean available = enabled && priceValid && stockInitialized && stockQuantity > 0;
            skuVo.setStockInitialized(stockInitialized);
            skuVo.setStockQuantity(stockInitialized ? stockQuantity : null);
            skuVo.setAvailable(available);
            skuVo.setSoldOut(enabled && (!stockInitialized || stockQuantity <= 0));
            vo.getSkus().add(skuVo);
        }

        // ---------- 评价（仅未删除且显示） ----------
        MallReviewSummaryVo summary = ddProductReviewMapper.selectReviewSummary(spuId);
        int reviewCount = summary == null || summary.getReviewCount() == null ? 0 : summary.getReviewCount();
        vo.setReviewCount(reviewCount);
        if (reviewCount > 0 && summary.getAvgScore() != null) {
            vo.setReviewAvgScore(BigDecimal.valueOf(summary.getAvgScore())
                    .setScale(1, RoundingMode.HALF_UP).doubleValue());
        }
        if (reviewCount > 0) {
            List<MallReviewVo> reviews = ddProductReviewMapper.selectMallReviews(spuId, DETAIL_REVIEW_LIMIT);
            if (reviews != null) {
                for (MallReviewVo review : reviews) {
                    review.setReviewerName(maskReviewerName(review.getReviewerName()));
                }
                vo.setReviews(reviews);
            }
        }
        return vo;
    }

    // ==================== C13 商品公开评价分页 ====================

    @Override
    public MallReviewPageVo selectPublicReviews(Long spuId, Integer pageNumInput, Integer pageSizeInput) {
        if (spuId == null) {
            throw new BusinessException("商品ID不能为空");
        }
        int pageNum = pageNumInput == null || pageNumInput < 1 ? 1 : pageNumInput;
        int pageSize = pageSizeInput == null || pageSizeInput < 1 ? DEFAULT_PAGE_SIZE : pageSizeInput;
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }
        Page<MallReviewVo> page = new Page<>(pageNum, pageSize);
        page.setOptimizeCountSql(false);
        IPage<MallReviewVo> result = ddProductReviewMapper.selectMallReviewPage(page, spuId);
        List<MallReviewVo> records = result == null || result.getRecords() == null
                ? new ArrayList<>() : result.getRecords();
        for (MallReviewVo review : records) {
            review.setReviewerName(maskReviewerName(review.getReviewerName()));
        }
        long total = result == null ? 0L : result.getTotal();
        MallReviewSummaryVo summary = ddProductReviewMapper.selectReviewSummary(spuId);
        int reviewCount = summary == null || summary.getReviewCount() == null ? 0 : summary.getReviewCount();
        MallReviewPageVo vo = new MallReviewPageVo();
        vo.setList(records);
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setHasMore((long) pageNum * pageSize < total);
        vo.setReviewCount(reviewCount);
        if (reviewCount > 0 && summary.getAvgScore() != null) {
            vo.setReviewAvgScore(BigDecimal.valueOf(summary.getAvgScore())
                    .setScale(1, RoundingMode.HALF_UP).doubleValue());
        }
        return vo;
    }

    // ==================== A17 商城公告 ====================

    @Override
    public List<MallNoticeListVo> selectNoticeList() {
        return selectNoticeListWithLimit(null);
    }

    @Override
    public MallNoticeDetailVo selectNoticeDetail(Long noticeId) {
        if (noticeId == null) {
            throw new BusinessException("公告ID不能为空");
        }
        MallNoticeDetailVo detail = mallNoticeMapper.selectMallNoticeDetail(noticeId);
        if (detail == null) {
            throw new BusinessException("公告不存在或已下线");
        }
        return detail;
    }

    // ==================== 私有方法 ====================

    private List<MallNoticeListVo> selectNoticeListWithLimit(Integer limit) {
        List<MallNoticeListVo> list = mallNoticeMapper.selectMallNoticeList(limit);
        return list == null ? new ArrayList<>() : list;
    }

    private List<MallProductCardVo> queryRecommendProducts(Map<Long, DdProductCategory> validCategories, int limit) {
        if (validCategories.isEmpty()) {
            return new ArrayList<>();
        }
        List<MallProductCardVo> list = ddProductSpuMapper.selectRecommendProducts(
                new ArrayList<>(validCategories.keySet()), limit);
        return list == null ? new ArrayList<>() : list;
    }

    private String maskReviewerName(String nickname) {
        if (!StringUtils.hasText(nickname)) {
            return "匿名用户";
        }
        String value = nickname.trim();
        return value.substring(0, 1) + "**";
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
