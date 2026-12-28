package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.product.ProductDetailVo;
import com.ddmc.service.dto.product.ProductListQuery;
import com.ddmc.service.dto.product.ProductListVo;
import com.ddmc.service.dto.product.ProductSaveCommand;
import com.ddmc.service.mapper.DdProductImageMapper;
import com.ddmc.service.mapper.DdProductSkuMapper;
import com.ddmc.service.mapper.DdProductSkuSpecMapper;
import com.ddmc.service.mapper.DdProductSpecMapper;
import com.ddmc.service.mapper.DdProductSpecValueMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.service.IDdProductCategoryService;
import com.ddmc.service.service.IDdProductImageService;
import com.ddmc.service.service.IDdProductService;
import com.ddmc.service.service.IDdProductSkuService;
import com.ddmc.service.service.IDdProductSkuSpecService;
import com.ddmc.service.service.IDdProductSpecService;
import com.ddmc.service.service.IDdProductSpecValueService;
import com.ddmc.service.service.IDdProductSpuService;
import com.ddmc.service.support.MoneySupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * 商品管理聚合服务实现（jsj-service）
 *
 * <p>业务不变量：</p>
 * <ul>
 *     <li>SPU、规格、规格值、SKU、SKU规格关联、图片统一由本服务在同一个事务中维护</li>
 *     <li>无规格商品生成唯一默认SKU，spec_key = DEFAULT；多规格商品的 spec_key 由后端按规格ID与规格值ID规范化生成</li>
 *     <li>同一SPU下规格组合不重复，SKU必须完整覆盖全部规格组合</li>
 *     <li>已存在的SKU保持稳定ID与规格含义：规格组合未变化时保留原SKU ID与配置；不允许把旧SKU ID复用到不同规格组合</li>
 *     <li>被订单/购物车/库存/评价引用的SKU：禁止物理删除，禁止修改规格组合，仅允许修改价格等普通信息与停用</li>
 *     <li>被业务引用的SKU所依赖的规格、规格值及关联记录不允许删除或改名</li>
 *     <li>商品编码、SKU编码、条码全局唯一（包含已逻辑删除数据占用的值）</li>
 *     <li>新增商品固定为草稿；普通保存不允许修改上下架状态；上下架/推荐通过独立接口并校验版本号</li>
 *     <li>SPU使用 version 字段做乐观锁，更新失败整体回滚并给出明确提示</li>
 *     <li>上架前校验分类有效、至少一个启用SKU、售价合法、规格关系完整、存在有效展示图</li>
 *     <li>金额字段统一使用人民币“分”（Long）</li>
 * </ul>
 */
@Service
@Slf4j
public class DdProductServiceImpl implements IDdProductService {

    /** 上下架状态：草稿 */
    private static final int PUBLISH_STATUS_DRAFT = 0;
    /** 上下架状态：已上架 */
    private static final int PUBLISH_STATUS_ONLINE = 1;
    /** 上下架状态：已下架 */
    private static final int PUBLISH_STATUS_OFFLINE = 2;
    /** SKU状态：停用 */
    private static final int SKU_STATUS_DISABLED = 0;
    /** SKU状态：启用 */
    private static final int SKU_STATUS_ENABLED = 1;
    /** 分类状态：启用 */
    private static final int CATEGORY_STATUS_ENABLED = 1;
    /** 无规格商品的默认规格组合键 */
    private static final String DEFAULT_SPEC_KEY = "DEFAULT";
    /** 图片类型：展示图 */
    private static final int IMAGE_TYPE_DISPLAY = 1;
    /** 图片类型：详情图 */
    private static final int IMAGE_TYPE_DETAIL = 2;
    private static final int MAX_SPEC_COUNT = 5;
    private static final int MAX_SPEC_VALUE_COUNT = 20;
    private static final int MAX_SKU_COUNT = 200;
    private static final int MAX_IMAGE_COUNT = 20;
    private static final int MAX_URL_LENGTH = 512;
    private static final int MAX_DETAIL_CONTENT_LENGTH = 1000000;
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    /** 并发冲突统一提示 */
    private static final String CONFLICT_MESSAGE = "商品信息已被其他操作修改，请刷新页面后重试";

    @Resource
    private IDdProductSpuService ddProductSpuService;
    @Resource
    private IDdProductSkuService ddProductSkuService;
    @Resource
    private IDdProductSpecService ddProductSpecService;
    @Resource
    private IDdProductSpecValueService ddProductSpecValueService;
    @Resource
    private IDdProductSkuSpecService ddProductSkuSpecService;
    @Resource
    private IDdProductImageService ddProductImageService;
    @Resource
    private IDdProductCategoryService ddProductCategoryService;

    @Resource
    private DdProductSpuMapper ddProductSpuMapper;
    @Resource
    private DdProductSkuMapper ddProductSkuMapper;
    @Resource
    private DdProductSpecMapper ddProductSpecMapper;
    @Resource
    private DdProductSpecValueMapper ddProductSpecValueMapper;
    @Resource
    private DdProductSkuSpecMapper ddProductSkuSpecMapper;
    @Resource
    private DdProductImageMapper ddProductImageMapper;

    // ==================== 查询 ====================

    @Override
    public void prepareQuery(ProductListQuery query) {
        if (query == null) {
            return;
        }
        // categoryIds 只由服务层按分类树计算，忽略前端直接传入的值
        query.setCategoryIds(query.getCategoryId() == null
                ? null : resolveCategoryIds(query.getCategoryId()));
    }

    @Override
    public List<Long> resolveCategoryIds(Long categoryId) {
        return collectCategoryIds(categoryId);
    }

    @Override
    public List<ProductListVo> selectProductList(ProductListQuery query) {
        // 仅执行商品列表 SQL，不做任何额外查询，避免干扰调用方已开启的分页
        return ddProductSpuMapper.selectProductList(query == null ? new ProductListQuery() : query);
    }

    @Override
    public ProductDetailVo selectProductDetail(Long id) {
        if (id == null) {
            throw new BusinessException("商品ID不能为空");
        }
        DdProductSpu spu = ddProductSpuService.getById(id);
        if (spu == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        ProductDetailVo vo = new ProductDetailVo();
        vo.setId(spu.getId());
        vo.setCategoryId(spu.getCategoryId());
        vo.setSpuCode(spu.getSpuCode());
        vo.setSpuName(spu.getSpuName());
        vo.setSubtitle(spu.getSubtitle());
        vo.setBrandName(spu.getBrandName());
        vo.setOriginPlace(spu.getOriginPlace());
        vo.setStorageType(spu.getStorageType());
        vo.setStorageDesc(spu.getStorageDesc());
        vo.setDetailContent(spu.getDetailContent());
        vo.setPublishStatus(spu.getPublishStatus());
        vo.setIsRecommend(spu.getIsRecommend());
        vo.setVersion(spu.getVersion());
        vo.setCreateTime(spu.getCreateTime());
        vo.setUpdateTime(spu.getUpdateTime());

        DdProductCategory category = spu.getCategoryId() == null ? null : ddProductCategoryService.getById(spu.getCategoryId());
        if (category != null) {
            vo.setCategoryName(category.getCategoryName());
        }

        List<DdProductSpec> specs = listSpecs(id);
        List<DdProductSpecValue> allValues = listSpecValues(specs);
        Map<Long, List<DdProductSpecValue>> valuesBySpec = new HashMap<>();
        Map<Long, String> valueNameMap = new HashMap<>();
        for (DdProductSpecValue value : allValues) {
            valuesBySpec.computeIfAbsent(value.getSpecId(), key -> new ArrayList<>()).add(value);
            valueNameMap.put(value.getId(), value.getValueName());
        }
        for (DdProductSpec spec : specs) {
            ProductDetailVo.SpecVo specVo = new ProductDetailVo.SpecVo();
            specVo.setId(spec.getId());
            specVo.setSpecName(spec.getSpecName());
            specVo.setSortOrder(spec.getSortOrder());
            for (DdProductSpecValue value : valuesBySpec.getOrDefault(spec.getId(), Collections.emptyList())) {
                ProductDetailVo.SpecValueVo valueVo = new ProductDetailVo.SpecValueVo();
                valueVo.setId(value.getId());
                valueVo.setValueName(value.getValueName());
                valueVo.setSortOrder(value.getSortOrder());
                specVo.getValues().add(valueVo);
            }
            vo.getSpecs().add(specVo);
        }

        List<DdProductSku> skus = ddProductSkuService.list(Wrappers.<DdProductSku>lambdaQuery()
                .eq(DdProductSku::getSpuId, id)
                .orderByAsc(DdProductSku::getSortOrder)
                .orderByAsc(DdProductSku::getId));
        Map<Long, Map<Long, Long>> skuSpecValueMap = new HashMap<>();
        if (!skus.isEmpty()) {
            List<Long> skuIds = new ArrayList<>();
            for (DdProductSku sku : skus) {
                skuIds.add(sku.getId());
            }
            List<DdProductSkuSpec> relations = ddProductSkuSpecService.list(Wrappers.<DdProductSkuSpec>lambdaQuery()
                    .in(DdProductSkuSpec::getSkuId, skuIds));
            for (DdProductSkuSpec relation : relations) {
                skuSpecValueMap.computeIfAbsent(relation.getSkuId(), key -> new HashMap<>())
                        .put(relation.getSpecId(), relation.getSpecValueId());
            }
        }

        List<DdProductImage> images = ddProductImageService.list(Wrappers.<DdProductImage>lambdaQuery()
                .eq(DdProductImage::getSpuId, id)
                .orderByAsc(DdProductImage::getImageType)
                .orderByAsc(DdProductImage::getSortOrder)
                .orderByAsc(DdProductImage::getId));
        Map<Long, String> skuImageMap = new HashMap<>();
        for (DdProductImage image : images) {
            if (image.getSkuId() != null && Objects.equals(image.getImageType(), IMAGE_TYPE_DISPLAY)
                    && StringUtils.hasText(image.getImageUrl())) {
                skuImageMap.putIfAbsent(image.getSkuId(), image.getImageUrl());
            }
        }
        for (DdProductImage image : images) {
            if (image.getSkuId() != null) {
                continue;
            }
            ProductDetailVo.ImageVo imageVo = new ProductDetailVo.ImageVo();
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

        for (DdProductSku sku : skus) {
            ProductDetailVo.SkuVo skuVo = new ProductDetailVo.SkuVo();
            skuVo.setId(sku.getId());
            skuVo.setSkuCode(sku.getSkuCode());
            skuVo.setSkuName(sku.getSkuName());
            skuVo.setBarcode(sku.getBarcode());
            skuVo.setUnitName(sku.getUnitName());
            skuVo.setNetWeightG(sku.getNetWeightG());
            skuVo.setShelfLifeDays(sku.getShelfLifeDays());
            skuVo.setSalePriceCent(sku.getSalePriceCent());
            skuVo.setMarketPriceCent(sku.getMarketPriceCent());
            skuVo.setStatus(sku.getStatus());
            skuVo.setSortOrder(sku.getSortOrder());
            skuVo.setSpecKey(sku.getSpecKey());
            skuVo.setImageUrl(skuImageMap.get(sku.getId()));
            skuVo.setReferenced(ddProductSkuMapper.countBusinessRefs(sku.getId()) > 0);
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
            skuVo.setSpecText(specTexts.isEmpty() ? "默认" : String.join(" / ", specTexts));
            vo.getSkus().add(skuVo);
        }
        return vo;
    }

    // ==================== 新增/编辑 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveProduct(ProductSaveCommand command) {
        if (command == null) {
            throw new BusinessException("商品信息不能为空");
        }
        Long operatorId = command.getOperatorId();
        boolean creating = command.getId() == null;
        DdProductSpu existing = null;
        if (!creating) {
            // 先锁定商品行（SELECT ... FOR UPDATE）：与库存初始化/库存变动使用同一把锁，
            // 锁后再读取SKU与引用关系，避免使用过期快照；同时防止并发删除/修改SKU与创建库存记录
            existing = ddProductSpuMapper.lockById(command.getId());
            if (existing == null) {
                throw new BusinessException("商品不存在或已删除");
            }
        }

        // ---------- 1. 基础信息校验 ----------
        String spuCode = normalizeText(command.getSpuCode());
        String spuName = normalizeText(command.getSpuName());
        String subtitle = normalizeText(command.getSubtitle());
        String brandName = normalizeText(command.getBrandName());
        String originPlace = normalizeText(command.getOriginPlace());
        String storageDesc = normalizeText(command.getStorageDesc());
        String detailContent = command.getDetailContent() == null ? "" : command.getDetailContent();
        int storageType = command.getStorageType() == null ? 0 : command.getStorageType();
        int isRecommend = command.getIsRecommend() == null
                ? (existing == null ? 0 : safeInt(existing.getIsRecommend(), 0))
                : command.getIsRecommend();

        // 状态控制：新增固定为草稿；编辑不允许通过普通保存接口修改上下架状态
        int publishStatus;
        if (creating) {
            publishStatus = PUBLISH_STATUS_DRAFT;
        } else {
            int currentStatus = safeInt(existing.getPublishStatus(), PUBLISH_STATUS_DRAFT);
            if (command.getPublishStatus() != null && command.getPublishStatus() != currentStatus) {
                throw new BusinessException("商品上下架状态请通过上架/下架操作变更");
            }
            publishStatus = currentStatus;
        }
        // 乐观锁：编辑必须携带详情返回的版本号
        Integer clientVersion = command.getVersion();
        if (!creating && clientVersion == null) {
            throw new BusinessException("商品版本号不能为空，请刷新页面后重试");
        }

        validateBasicFields(spuCode, spuName, subtitle, brandName, originPlace, storageDesc, detailContent,
                storageType, publishStatus, isRecommend);
        Long categoryId = command.getCategoryId();
        if (categoryId == null) {
            throw new BusinessException("商品分类不能为空");
        }
        DdProductCategory category = ddProductCategoryService.getById(categoryId);
        if (category == null) {
            throw new BusinessException("商品分类不存在或已删除");
        }
        checkSpuCodeUnique(spuCode, creating ? null : existing.getId());

        // ---------- 2. 规格校验 ----------
        List<ProductSaveCommand.SpecItem> specItems = command.getSpecs() == null
                ? Collections.emptyList() : command.getSpecs();
        validateSpecItems(specItems);

        // ---------- 3. SKU 校验 + 规格组合完整性 ----------
        List<ProductSaveCommand.SkuItem> skuItems = command.getSkus() == null
                ? Collections.emptyList() : command.getSkus();
        validateSkuItems(skuItems);
        validateSkuSpecCoverage(specItems, skuItems);

        // ---------- 4. 图片校验 ----------
        List<String> displayUrls = normalizeImageUrls(command.getDisplayImages(), "展示图");
        List<String> detailUrls = normalizeImageUrls(command.getDetailImages(), "详情图");

        // ---------- 5. 已上架商品编辑后仍需满足上架条件 ----------
        if (publishStatus == PUBLISH_STATUS_ONLINE) {
            validatePublishableForSave(category, skuItems, displayUrls);
        }

        // ---------- 6. 已有SKU及业务引用快照 ----------
        SaveContext ctx = buildSaveContext(creating ? null : existing.getId());

        // ---------- 7. 写入 SPU（编辑时校验旧版本号并原子递增） ----------
        Long spuId;
        if (creating) {
            DdProductSpu spu = new DdProductSpu();
            spu.setCategoryId(categoryId);
            spu.setSpuCode(spuCode);
            spu.setSpuName(spuName);
            spu.setSubtitle(subtitle);
            spu.setBrandName(brandName);
            spu.setOriginPlace(originPlace);
            spu.setStorageType(storageType);
            spu.setStorageDesc(storageDesc);
            spu.setDetailContent(detailContent);
            spu.setPublishStatus(PUBLISH_STATUS_DRAFT);
            spu.setIsRecommend(isRecommend);
            spu.setSortOrder(0);
            spu.setVersion(0);
            spu.setIsDelete(0);
            spu.setCreateBy(operatorId);
            spu.setUpdateBy(operatorId);
            try {
                ddProductSpuService.save(spu);
            } catch (DuplicateKeyException e) {
                log.warn("新增商品触发唯一约束冲突, spuCode={}", spuCode, e);
                throw new BusinessException("商品编码已存在：" + spuCode);
            }
            spuId = spu.getId();
        } else {
            LambdaUpdateWrapper<DdProductSpu> updateWrapper = Wrappers.<DdProductSpu>lambdaUpdate()
                    .eq(DdProductSpu::getId, existing.getId())
                    .eq(DdProductSpu::getVersion, clientVersion)
                    .set(DdProductSpu::getCategoryId, categoryId)
                    .set(DdProductSpu::getSpuCode, spuCode)
                    .set(DdProductSpu::getSpuName, spuName)
                    .set(DdProductSpu::getSubtitle, subtitle)
                    .set(DdProductSpu::getBrandName, brandName)
                    .set(DdProductSpu::getOriginPlace, originPlace)
                    .set(DdProductSpu::getStorageType, storageType)
                    .set(DdProductSpu::getStorageDesc, storageDesc)
                    .set(DdProductSpu::getDetailContent, detailContent)
                    .set(DdProductSpu::getIsRecommend, isRecommend)
                    .set(DdProductSpu::getUpdateBy, operatorId)
                    .setSql("version = version + 1");
            boolean updated;
            try {
                updated = ddProductSpuService.update(updateWrapper);
            } catch (DuplicateKeyException e) {
                log.warn("修改商品触发唯一约束冲突, spuId={}, spuCode={}", existing.getId(), spuCode, e);
                throw new BusinessException("商品编码已存在：" + spuCode);
            }
            if (!updated) {
                throw new BusinessException(CONFLICT_MESSAGE);
            }
            spuId = existing.getId();
        }

        // ---------- 8. 写入规格（规格 / 规格值） ----------
        SpecWriteResult specResult = saveSpecs(ctx, spuId, specItems, operatorId);

        // ---------- 9. 写入 SKU 及 SKU 规格关联 ----------
        Map<Long, String> skuImageUrls = saveSkus(ctx, spuId, skuItems, specItems, specResult, operatorId);

        // ---------- 10. 写入图片 ----------
        saveImages(spuId, displayUrls, detailUrls, skuImageUrls, operatorId);

        return spuId;
    }

    // ==================== 上下架 / 推荐 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changePublishStatus(Long id, Integer publishStatus, Long operatorId) {
        if (id == null) {
            throw new BusinessException("商品ID不能为空");
        }
        if (publishStatus == null || (publishStatus != PUBLISH_STATUS_ONLINE && publishStatus != PUBLISH_STATUS_OFFLINE)) {
            throw new BusinessException("上下架状态不合法");
        }
        DdProductSpu spu = ddProductSpuService.getById(id);
        if (spu == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        int current = safeInt(spu.getPublishStatus(), PUBLISH_STATUS_DRAFT);
        if (current == publishStatus) {
            return true;
        }
        if (publishStatus == PUBLISH_STATUS_OFFLINE && current == PUBLISH_STATUS_DRAFT) {
            throw new BusinessException("草稿商品无需下架，请先上架");
        }
        if (publishStatus == PUBLISH_STATUS_ONLINE) {
            validatePublishable(spu);
        }
        // 乐观锁：校验当前版本号并原子递增，避免覆盖并发编辑
        LambdaUpdateWrapper<DdProductSpu> updateWrapper = Wrappers.<DdProductSpu>lambdaUpdate()
                .eq(DdProductSpu::getId, id)
                .eq(DdProductSpu::getVersion, safeInt(spu.getVersion(), 0))
                .set(DdProductSpu::getPublishStatus, publishStatus)
                .set(DdProductSpu::getUpdateBy, operatorId)
                .setSql("version = version + 1");
        if (!ddProductSpuService.update(updateWrapper)) {
            throw new BusinessException(CONFLICT_MESSAGE);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeRecommend(Long id, Integer isRecommend, Long operatorId) {
        if (id == null) {
            throw new BusinessException("商品ID不能为空");
        }
        if (isRecommend == null || (isRecommend != 0 && isRecommend != 1)) {
            throw new BusinessException("推荐状态不合法");
        }
        DdProductSpu spu = ddProductSpuService.getById(id);
        if (spu == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if (Objects.equals(spu.getIsRecommend(), isRecommend)) {
            return true;
        }
        LambdaUpdateWrapper<DdProductSpu> updateWrapper = Wrappers.<DdProductSpu>lambdaUpdate()
                .eq(DdProductSpu::getId, id)
                .eq(DdProductSpu::getVersion, safeInt(spu.getVersion(), 0))
                .set(DdProductSpu::getIsRecommend, isRecommend)
                .set(DdProductSpu::getUpdateBy, operatorId)
                .setSql("version = version + 1");
        if (!ddProductSpuService.update(updateWrapper)) {
            throw new BusinessException(CONFLICT_MESSAGE);
        }
        return true;
    }

    // ==================== 基础校验 ====================

    private void validateBasicFields(String spuCode, String spuName, String subtitle, String brandName,
                                     String originPlace, String storageDesc, String detailContent,
                                     int storageType, int publishStatus, int isRecommend) {
        if (!StringUtils.hasText(spuName)) {
            throw new BusinessException("商品名称不能为空");
        }
        if (spuName.length() > 128) {
            throw new BusinessException("商品名称长度不能超过128个字符");
        }
        if (!StringUtils.hasText(spuCode)) {
            throw new BusinessException("商品编码不能为空");
        }
        if (spuCode.length() > 64) {
            throw new BusinessException("商品编码长度不能超过64个字符");
        }
        if (!CODE_PATTERN.matcher(spuCode).matches()) {
            throw new BusinessException("商品编码只能包含字母、数字、下划线和中划线");
        }
        if (subtitle.length() > 255) {
            throw new BusinessException("副标题长度不能超过255个字符");
        }
        if (brandName.length() > 100) {
            throw new BusinessException("品牌名称长度不能超过100个字符");
        }
        if (originPlace.length() > 128) {
            throw new BusinessException("商品产地长度不能超过128个字符");
        }
        if (storageType < 0 || storageType > 3) {
            throw new BusinessException("储存类型不合法");
        }
        if (storageDesc.length() > 255) {
            throw new BusinessException("储存说明长度不能超过255个字符");
        }
        if (detailContent.length() > MAX_DETAIL_CONTENT_LENGTH) {
            throw new BusinessException("商品详情内容过长");
        }
        if (publishStatus != PUBLISH_STATUS_DRAFT && publishStatus != PUBLISH_STATUS_ONLINE
                && publishStatus != PUBLISH_STATUS_OFFLINE) {
            throw new BusinessException("商品上下架状态不合法");
        }
        if (isRecommend != 0 && isRecommend != 1) {
            throw new BusinessException("商品推荐状态不合法");
        }
    }

    private void validateSpecItems(List<ProductSaveCommand.SpecItem> specItems) {
        if (specItems.size() > MAX_SPEC_COUNT) {
            throw new BusinessException("销售规格数量不能超过" + MAX_SPEC_COUNT + "个");
        }
        Set<String> specNames = new HashSet<>();
        Set<String> clientKeys = new HashSet<>();
        for (ProductSaveCommand.SpecItem item : specItems) {
            if (item == null) {
                throw new BusinessException("销售规格数据不能为空");
            }
            String specName = normalizeText(item.getSpecName());
            if (!StringUtils.hasText(specName)) {
                throw new BusinessException("规格名称不能为空");
            }
            if (specName.length() > 64) {
                throw new BusinessException("规格名称长度不能超过64个字符");
            }
            if (!specNames.add(specName.toLowerCase(Locale.ROOT))) {
                throw new BusinessException("规格名称重复：" + specName);
            }
            List<ProductSaveCommand.ValueItem> values = item.getValues() == null
                    ? Collections.emptyList() : item.getValues();
            if (values.isEmpty()) {
                throw new BusinessException("规格「" + specName + "」至少需要一个规格值");
            }
            if (values.size() > MAX_SPEC_VALUE_COUNT) {
                throw new BusinessException("规格「" + specName + "」的规格值数量不能超过" + MAX_SPEC_VALUE_COUNT + "个");
            }
            Set<String> valueNames = new HashSet<>();
            for (ProductSaveCommand.ValueItem value : values) {
                if (value == null) {
                    throw new BusinessException("规格值数据不能为空");
                }
                String valueName = normalizeText(value.getValueName());
                if (!StringUtils.hasText(valueName)) {
                    throw new BusinessException("规格「" + specName + "」的规格值名称不能为空");
                }
                if (valueName.length() > 64) {
                    throw new BusinessException("规格值名称长度不能超过64个字符");
                }
                if (!valueNames.add(valueName.toLowerCase(Locale.ROOT))) {
                    throw new BusinessException("规格「" + specName + "」下规格值重复：" + valueName);
                }
                String clientKey = normalizeText(value.getClientKey());
                if (!StringUtils.hasText(clientKey)) {
                    throw new BusinessException("规格值引用键不能为空");
                }
                if (!clientKeys.add(clientKey)) {
                    throw new BusinessException("规格值引用键重复：" + clientKey);
                }
            }
        }
    }

    private void validateSkuItems(List<ProductSaveCommand.SkuItem> skuItems) {
        if (skuItems.isEmpty()) {
            throw new BusinessException("至少需要维护一个SKU");
        }
        if (skuItems.size() > MAX_SKU_COUNT) {
            throw new BusinessException("SKU数量不能超过" + MAX_SKU_COUNT + "个");
        }
        Set<String> codes = new HashSet<>();
        Set<String> barcodes = new HashSet<>();
        for (ProductSaveCommand.SkuItem sku : skuItems) {
            if (sku == null) {
                throw new BusinessException("SKU数据不能为空");
            }
            String skuCode = normalizeText(sku.getSkuCode());
            if (!StringUtils.hasText(skuCode)) {
                throw new BusinessException("SKU编码不能为空");
            }
            if (skuCode.length() > 64) {
                throw new BusinessException("SKU编码长度不能超过64个字符");
            }
            if (!CODE_PATTERN.matcher(skuCode).matches()) {
                throw new BusinessException("SKU编码只能包含字母、数字、下划线和中划线：" + skuCode);
            }
            if (!codes.add(skuCode.toLowerCase(Locale.ROOT))) {
                throw new BusinessException("SKU编码重复：" + skuCode);
            }
            String skuName = normalizeText(sku.getSkuName());
            if (!StringUtils.hasText(skuName)) {
                throw new BusinessException("SKU名称不能为空");
            }
            if (skuName.length() > 128) {
                throw new BusinessException("SKU名称长度不能超过128个字符");
            }
            String unitName = normalizeText(sku.getUnitName());
            if (!StringUtils.hasText(unitName)) {
                throw new BusinessException("SKU销售单位不能为空");
            }
            if (unitName.length() > 16) {
                throw new BusinessException("SKU销售单位长度不能超过16个字符");
            }
            String barcode = normalizeText(sku.getBarcode());
            if (barcode.length() > 64) {
                throw new BusinessException("SKU条码长度不能超过64个字符");
            }
            if (StringUtils.hasText(barcode) && !barcodes.add(barcode.toLowerCase(Locale.ROOT))) {
                throw new BusinessException("SKU条码重复：" + barcode);
            }
            if (sku.getSalePriceCent() == null) {
                throw new BusinessException("SKU售价不能为空：" + skuCode);
            }
            if (sku.getSalePriceCent() < 0) {
                throw new BusinessException("SKU售价不能小于0：" + skuCode);
            }
            if (sku.getSalePriceCent() > MoneySupport.MAX_PRICE_CENT) {
                throw new BusinessException("SKU售价不能超过" + MoneySupport.MAX_PRICE_YUAN_TEXT + "元：" + skuCode);
            }
            if (sku.getMarketPriceCent() != null && sku.getMarketPriceCent() < 0) {
                throw new BusinessException("SKU参考价不能小于0：" + skuCode);
            }
            if (sku.getMarketPriceCent() != null && sku.getMarketPriceCent() > MoneySupport.MAX_PRICE_CENT) {
                throw new BusinessException("SKU参考价不能超过" + MoneySupport.MAX_PRICE_YUAN_TEXT + "元：" + skuCode);
            }
            if (sku.getNetWeightG() != null && sku.getNetWeightG() < 0) {
                throw new BusinessException("SKU净重不能小于0：" + skuCode);
            }
            if (sku.getShelfLifeDays() != null && sku.getShelfLifeDays() < 0) {
                throw new BusinessException("SKU保质期不能小于0：" + skuCode);
            }
            int status = sku.getStatus() == null ? SKU_STATUS_ENABLED : sku.getStatus();
            if (status != SKU_STATUS_DISABLED && status != SKU_STATUS_ENABLED) {
                throw new BusinessException("SKU状态不合法：" + skuCode);
            }
            if (normalizeText(sku.getImageUrl()).length() > MAX_URL_LENGTH) {
                throw new BusinessException("SKU图片路径长度不能超过" + MAX_URL_LENGTH + "个字符");
            }
        }
    }

    /**
     * 校验 SKU 与规格组合的匹配关系：无规格商品仅允许一个默认SKU；多规格商品必须完整覆盖全部规格组合且不重复
     */
    private void validateSkuSpecCoverage(List<ProductSaveCommand.SpecItem> specItems,
                                         List<ProductSaveCommand.SkuItem> skuItems) {
        if (specItems.isEmpty()) {
            if (skuItems.size() != 1) {
                throw new BusinessException("无规格商品只能维护一个默认SKU");
            }
            ProductSaveCommand.SkuItem only = skuItems.get(0);
            if (only.getSpecValueKeys() != null && !only.getSpecValueKeys().isEmpty()) {
                throw new BusinessException("无规格商品的SKU不能关联规格值");
            }
            return;
        }
        Map<String, Integer> keyToSpecIndex = new HashMap<>();
        for (int i = 0; i < specItems.size(); i++) {
            for (ProductSaveCommand.ValueItem value : specItems.get(i).getValues()) {
                keyToSpecIndex.put(normalizeText(value.getClientKey()), i);
            }
        }
        // 按规格顺序生成期望的规格组合签名
        List<String> expected = new ArrayList<>();
        expected.add("");
        for (int i = 0; i < specItems.size(); i++) {
            List<String> next = new ArrayList<>();
            for (String prefix : expected) {
                for (ProductSaveCommand.ValueItem value : specItems.get(i).getValues()) {
                    String pair = i + ":" + normalizeText(value.getClientKey());
                    next.add(prefix.isEmpty() ? pair : prefix + "|" + pair);
                }
            }
            expected = next;
            if (expected.size() > MAX_SKU_COUNT) {
                throw new BusinessException("规格组合数量超过上限" + MAX_SKU_COUNT + "个，请减少规格或规格值");
            }
        }
        if (skuItems.size() != expected.size()) {
            throw new BusinessException("SKU数量与规格组合数量不一致，应包含" + expected.size() + "个SKU");
        }
        Set<String> expectedSet = new HashSet<>(expected);
        Set<String> actualSet = new HashSet<>();
        for (ProductSaveCommand.SkuItem sku : skuItems) {
            List<String> keys = sku.getSpecValueKeys() == null ? Collections.emptyList() : sku.getSpecValueKeys();
            if (keys.size() != specItems.size()) {
                throw new BusinessException("SKU「" + normalizeText(sku.getSkuCode()) + "」的规格组合不完整");
            }
            TreeMap<Integer, String> pairs = new TreeMap<>();
            for (String raw : keys) {
                String key = normalizeText(raw);
                Integer specIndex = keyToSpecIndex.get(key);
                if (specIndex == null) {
                    throw new BusinessException("SKU「" + normalizeText(sku.getSkuCode()) + "」引用了不存在的规格值");
                }
                if (pairs.containsKey(specIndex)) {
                    throw new BusinessException("SKU「" + normalizeText(sku.getSkuCode()) + "」在同一规格下选择了多个规格值");
                }
                pairs.put(specIndex, key);
            }
            if (pairs.size() != specItems.size()) {
                throw new BusinessException("SKU「" + normalizeText(sku.getSkuCode()) + "」的规格组合不完整");
            }
            StringBuilder signature = new StringBuilder();
            for (Map.Entry<Integer, String> entry : pairs.entrySet()) {
                if (signature.length() > 0) {
                    signature.append('|');
                }
                signature.append(entry.getKey()).append(':').append(entry.getValue());
            }
            String sig = signature.toString();
            if (!expectedSet.contains(sig)) {
                throw new BusinessException("SKU「" + normalizeText(sku.getSkuCode()) + "」的规格组合无效");
            }
            if (!actualSet.add(sig)) {
                throw new BusinessException("SKU规格组合重复：" + normalizeText(sku.getSkuCode()));
            }
        }
        if (actualSet.size() != expectedSet.size()) {
            throw new BusinessException("SKU未覆盖全部规格组合");
        }
    }

    private List<String> normalizeImageUrls(List<String> urls, String label) {
        if (urls == null || urls.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> seen = new LinkedHashSet<>();
        for (String raw : urls) {
            String url = normalizeText(raw);
            if (!StringUtils.hasText(url)) {
                continue;
            }
            if (url.length() > MAX_URL_LENGTH) {
                throw new BusinessException(label + "路径长度不能超过" + MAX_URL_LENGTH + "个字符");
            }
            seen.add(url);
        }
        if (seen.size() > MAX_IMAGE_COUNT) {
            throw new BusinessException(label + "数量不能超过" + MAX_IMAGE_COUNT + "张");
        }
        return new ArrayList<>(seen);
    }

    private void validatePublishableForSave(DdProductCategory category, List<ProductSaveCommand.SkuItem> skuItems,
                                            List<String> displayUrls) {
        if (!Objects.equals(category.getStatus(), CATEGORY_STATUS_ENABLED)) {
            throw new BusinessException("商品分类已停用，不能上架");
        }
        if (displayUrls.isEmpty()) {
            throw new BusinessException("至少需要上传一张商品展示图才能上架");
        }
        int enabledCount = 0;
        for (ProductSaveCommand.SkuItem sku : skuItems) {
            int status = sku.getStatus() == null ? SKU_STATUS_ENABLED : sku.getStatus();
            if (status == SKU_STATUS_ENABLED) {
                enabledCount++;
                if (sku.getSalePriceCent() == null || sku.getSalePriceCent() <= 0) {
                    throw new BusinessException("启用中的SKU售价必须大于0：" + normalizeText(sku.getSkuCode()));
                }
            }
        }
        if (enabledCount == 0) {
            throw new BusinessException("至少需要一个启用中的SKU才能上架");
        }
    }

    private void checkSpuCodeUnique(String spuCode, Long excludeId) {
        long activeCount = ddProductSpuService.count(Wrappers.<DdProductSpu>lambdaQuery()
                .eq(DdProductSpu::getSpuCode, spuCode)
                .ne(excludeId != null, DdProductSpu::getId, excludeId));
        if (activeCount > 0) {
            throw new BusinessException("商品编码已存在：" + spuCode);
        }
        if (ddProductSpuMapper.countBySpuCodeIgnoreDelete(spuCode, excludeId) > 0) {
            throw new BusinessException("商品编码已被已删除商品占用，请更换商品编码");
        }
    }

    private void checkSkuCodeUnique(String skuCode, Long excludeId) {
        long activeCount = ddProductSkuService.count(Wrappers.<DdProductSku>lambdaQuery()
                .eq(DdProductSku::getSkuCode, skuCode)
                .ne(excludeId != null, DdProductSku::getId, excludeId));
        if (activeCount > 0) {
            throw new BusinessException("SKU编码已存在：" + skuCode);
        }
        if (ddProductSkuMapper.countBySkuCodeIgnoreDelete(skuCode, excludeId) > 0) {
            throw new BusinessException("SKU编码已被已删除SKU占用，请更换SKU编码：" + skuCode);
        }
    }

    private void checkBarcodeUnique(String barcode, Long excludeId) {
        if (!StringUtils.hasText(barcode)) {
            return;
        }
        long activeCount = ddProductSkuService.count(Wrappers.<DdProductSku>lambdaQuery()
                .eq(DdProductSku::getBarcode, barcode)
                .ne(excludeId != null, DdProductSku::getId, excludeId));
        if (activeCount > 0) {
            throw new BusinessException("SKU条码已存在：" + barcode);
        }
        if (ddProductSkuMapper.countByBarcodeIgnoreDelete(barcode, excludeId) > 0) {
            throw new BusinessException("SKU条码已被已删除SKU占用，请更换条码：" + barcode);
        }
    }

    // ==================== 规格写入 ====================

    /**
     * 写入规格与规格值，返回 clientKey 与数据库ID的映射。
     * <p>先校验归属与业务引用保护，再移除未保留数据（物理删除以释放唯一约束），最后写入。</p>
     */
    private SpecWriteResult saveSpecs(SaveContext ctx, Long spuId, List<ProductSaveCommand.SpecItem> specItems, Long operatorId) {
        // 1. 请求内ID重复校验
        Set<Long> requestSpecIds = new HashSet<>();
        Set<Long> requestValueIds = new HashSet<>();
        for (ProductSaveCommand.SpecItem item : specItems) {
            if (item.getId() != null && !requestSpecIds.add(item.getId())) {
                throw new BusinessException("规格ID重复：" + item.getId());
            }
            for (ProductSaveCommand.ValueItem value : item.getValues()) {
                if (value.getId() != null && !requestValueIds.add(value.getId())) {
                    throw new BusinessException("规格值ID重复：" + value.getId());
                }
            }
        }

        // 2. 加载已有规格/规格值快照
        List<DdProductSpec> existingSpecs = listSpecs(spuId);
        Map<Long, DdProductSpec> existingSpecMap = new HashMap<>();
        for (DdProductSpec spec : existingSpecs) {
            existingSpecMap.put(spec.getId(), spec);
        }
        Map<Long, List<DdProductSpecValue>> existingValuesBySpec = new HashMap<>();
        Map<Long, DdProductSpecValue> existingValueMap = new HashMap<>();
        for (DdProductSpecValue value : listSpecValues(existingSpecs)) {
            existingValuesBySpec.computeIfAbsent(value.getSpecId(), key -> new ArrayList<>()).add(value);
            existingValueMap.put(value.getId(), value);
        }

        // 3. 校验请求中的ID归属及名称变更保护（已被业务引用的SKU依赖的规格/规格值不允许改名）
        for (ProductSaveCommand.SpecItem item : specItems) {
            String specName = normalizeText(item.getSpecName());
            if (item.getId() != null) {
                DdProductSpec old = existingSpecMap.get(item.getId());
                if (old == null) {
                    throw new BusinessException("规格不存在或不属于当前商品：" + specName);
                }
                if (ctx.protectedSpecIds.contains(old.getId()) && !old.getSpecName().equals(specName)) {
                    throw new BusinessException("规格「" + old.getSpecName() + "」已被存在业务引用的SKU使用，不允许修改名称");
                }
            }
            for (ProductSaveCommand.ValueItem valueItem : item.getValues()) {
                if (valueItem.getId() == null) {
                    continue;
                }
                String valueName = normalizeText(valueItem.getValueName());
                DdProductSpecValue oldValue = existingValueMap.get(valueItem.getId());
                if (oldValue == null || item.getId() == null || !Objects.equals(oldValue.getSpecId(), item.getId())) {
                    throw new BusinessException("规格值不存在或不属于当前规格：" + valueName);
                }
                if (ctx.protectedValueIds.contains(oldValue.getId()) && !oldValue.getValueName().equals(valueName)) {
                    throw new BusinessException("规格值「" + oldValue.getValueName() + "」已被存在业务引用的SKU使用，不允许修改名称");
                }
            }
        }

        // 4. 校验未保留的规格/规格值是否被业务引用的SKU依赖
        for (DdProductSpec old : existingSpecs) {
            if (!requestSpecIds.contains(old.getId())) {
                if (ctx.protectedSpecIds.contains(old.getId())) {
                    throw new BusinessException("规格「" + old.getSpecName() + "」已被存在业务引用的SKU使用，不能删除");
                }
                continue;
            }
            Set<Long> keptValueIds = collectKeptValueIds(specItems, old.getId());
            for (DdProductSpecValue oldValue : existingValuesBySpec.getOrDefault(old.getId(), Collections.emptyList())) {
                if (!keptValueIds.contains(oldValue.getId()) && ctx.protectedValueIds.contains(oldValue.getId())) {
                    throw new BusinessException("规格值「" + oldValue.getValueName() + "」已被存在业务引用的SKU使用，不能删除");
                }
            }
        }

        // 5. 删除未保留的规格/规格值（规格/规格值/关联为聚合内数据，物理删除以释放唯一约束）
        for (DdProductSpec old : existingSpecs) {
            if (!requestSpecIds.contains(old.getId())) {
                ddProductSkuSpecMapper.deletePhysicallyBySpecId(old.getId());
                ddProductSpecValueMapper.deletePhysicallyBySpecId(old.getId());
                ddProductSpecMapper.deletePhysicallyById(old.getId());
                continue;
            }
            Set<Long> keptValueIds = collectKeptValueIds(specItems, old.getId());
            for (DdProductSpecValue oldValue : existingValuesBySpec.getOrDefault(old.getId(), Collections.emptyList())) {
                if (!keptValueIds.contains(oldValue.getId())) {
                    ddProductSkuSpecMapper.deletePhysicallyBySpecValueId(oldValue.getId());
                    ddProductSpecValueMapper.deletePhysicallyById(oldValue.getId());
                }
            }
        }

        // 6. 写入规格与规格值
        SpecWriteResult result = new SpecWriteResult();
        for (int i = 0; i < specItems.size(); i++) {
            ProductSaveCommand.SpecItem item = specItems.get(i);
            String specName = normalizeText(item.getSpecName());
            Long specId;
            if (item.getId() != null) {
                DdProductSpec old = existingSpecMap.get(item.getId());
                DdProductSpec update = new DdProductSpec();
                update.setId(old.getId());
                update.setSpecName(specName);
                update.setSortOrder(i);
                update.setUpdateBy(operatorId);
                ddProductSpecService.updateById(update);
                specId = old.getId();
            } else {
                DdProductSpec spec = new DdProductSpec();
                spec.setSpuId(spuId);
                spec.setSpecName(specName);
                spec.setSortOrder(i);
                spec.setIsDelete(0);
                spec.setCreateBy(operatorId);
                spec.setUpdateBy(operatorId);
                ddProductSpecService.save(spec);
                specId = spec.getId();
            }
            List<ProductSaveCommand.ValueItem> valueItems = item.getValues();
            for (int j = 0; j < valueItems.size(); j++) {
                ProductSaveCommand.ValueItem valueItem = valueItems.get(j);
                String valueName = normalizeText(valueItem.getValueName());
                String clientKey = normalizeText(valueItem.getClientKey());
                Long valueId;
                if (valueItem.getId() != null) {
                    DdProductSpecValue update = new DdProductSpecValue();
                    update.setId(valueItem.getId());
                    update.setValueName(valueName);
                    update.setSortOrder(j);
                    update.setUpdateBy(operatorId);
                    ddProductSpecValueService.updateById(update);
                    valueId = valueItem.getId();
                } else {
                    DdProductSpecValue value = new DdProductSpecValue();
                    value.setSpecId(specId);
                    value.setValueName(valueName);
                    value.setSortOrder(j);
                    value.setIsDelete(0);
                    value.setCreateBy(operatorId);
                    value.setUpdateBy(operatorId);
                    ddProductSpecValueService.save(value);
                    valueId = value.getId();
                }
                result.clientKeyToValueId.put(clientKey, valueId);
                result.valueIdToSpecId.put(valueId, specId);
            }
        }
        return result;
    }

    private Set<Long> collectKeptValueIds(List<ProductSaveCommand.SpecItem> specItems, Long specId) {
        Set<Long> keptValueIds = new HashSet<>();
        for (ProductSaveCommand.SpecItem item : specItems) {
            if (!Objects.equals(item.getId(), specId)) {
                continue;
            }
            for (ProductSaveCommand.ValueItem value : item.getValues()) {
                if (value.getId() != null) {
                    keptValueIds.add(value.getId());
                }
            }
        }
        return keptValueIds;
    }

    // ==================== SKU 写入 ====================

    /**
     * 写入 SKU 并维护 SKU 规格关联。
     * <p>已有SKU：规格组合必须与数据库一致（禁止把旧ID复用到不同规格组合），仅更新普通字段；
     * 未提交的已有SKU：被业务引用仅停用，未被引用才物理删除。</p>
     *
     * @return skuId -> SKU专属图片相对路径（无图片为空字符串）
     */
    private Map<Long, String> saveSkus(SaveContext ctx, Long spuId, List<ProductSaveCommand.SkuItem> skuItems,
                                       List<ProductSaveCommand.SpecItem> specItems,
                                       SpecWriteResult specResult, Long operatorId) {
        boolean noSpec = specItems.isEmpty();
        Map<Long, DdProductSku> existingMap = new HashMap<>();
        for (DdProductSku sku : ctx.existingSkus) {
            existingMap.put(sku.getId(), sku);
        }

        // 1. 请求内SKU ID重复、归属校验，预计算规格组合键；已有SKU禁止改变规格组合
        Set<Long> requestSkuIds = new HashSet<>();
        List<List<Long>> resolvedValueIds = new ArrayList<>(skuItems.size());
        List<String> resolvedSpecKeys = new ArrayList<>(skuItems.size());
        for (ProductSaveCommand.SkuItem item : skuItems) {
            String skuCode = normalizeText(item.getSkuCode());
            if (item.getId() != null) {
                if (!requestSkuIds.add(item.getId())) {
                    throw new BusinessException("SKU ID重复：" + item.getId());
                }
                if (!existingMap.containsKey(item.getId())) {
                    throw new BusinessException("SKU不存在或不属于当前商品：" + skuCode);
                }
                // 已被业务数据引用的SKU：禁止修改销售单位、净重等会改变实际销售规格含义的字段
                if (ctx.referencedSkuIds.contains(item.getId())) {
                    DdProductSku old = existingMap.get(item.getId());
                    if (!Objects.equals(normalizeText(old.getUnitName()), normalizeText(item.getUnitName()))) {
                        throw new BusinessException("SKU「" + skuCode + "」已被业务数据引用，不允许修改销售单位，如需变更请新增SKU");
                    }
                    if (!Objects.equals(old.getNetWeightG(), item.getNetWeightG())) {
                        throw new BusinessException("SKU「" + skuCode + "」已被业务数据引用，不允许修改净重，如需变更请新增SKU");
                    }
                }
            }
            List<Long> valueIds = new ArrayList<>();
            if (!noSpec) {
                for (String raw : item.getSpecValueKeys()) {
                    Long valueId = specResult.clientKeyToValueId.get(normalizeText(raw));
                    if (valueId == null) {
                        throw new BusinessException("SKU「" + skuCode + "」引用了不存在的规格值");
                    }
                    valueIds.add(valueId);
                }
            }
            String specKey = buildSpecKeyFromValueIds(valueIds, specResult.valueIdToSpecId);
            if (item.getId() != null) {
                String oldSpecKey = buildExistingSpecKey(ctx.relationsBySku.get(item.getId()));
                if (!oldSpecKey.equals(specKey)) {
                    throw new BusinessException("SKU「" + skuCode + "」的规格组合不可直接修改，请保留原SKU并新增规格组合");
                }
            }
            resolvedValueIds.add(valueIds);
            resolvedSpecKeys.add(specKey);
        }

        // 2. 先处理未提交的原有SKU：被业务引用仅停用（保留规格关联与业务数据），未被引用则物理删除以释放唯一约束
        for (DdProductSku old : ctx.existingSkus) {
            if (requestSkuIds.contains(old.getId())) {
                continue;
            }
            if (ctx.referencedSkuIds.contains(old.getId())) {
                DdProductSku disable = new DdProductSku();
                disable.setId(old.getId());
                disable.setStatus(SKU_STATUS_DISABLED);
                disable.setUpdateBy(operatorId);
                ddProductSkuService.updateById(disable);
            } else {
                ddProductSkuSpecMapper.deletePhysicallyBySkuId(old.getId());
                ddProductImageMapper.deletePhysicallyBySkuId(old.getId());
                ddProductSkuMapper.deletePhysicallyById(old.getId());
            }
        }

        // 3. 写入请求中的SKU
        Map<Long, String> skuImageUrls = new HashMap<>();
        for (int i = 0; i < skuItems.size(); i++) {
            ProductSaveCommand.SkuItem item = skuItems.get(i);
            String skuCode = normalizeText(item.getSkuCode());
            String skuName = normalizeText(item.getSkuName());
            String barcode = normalizeText(item.getBarcode());
            String unitName = normalizeText(item.getUnitName());
            int status = item.getStatus() == null ? SKU_STATUS_ENABLED : item.getStatus();
            List<Long> valueIds = resolvedValueIds.get(i);
            String specKey = resolvedSpecKeys.get(i);

            checkSkuCodeUnique(skuCode, item.getId());
            checkBarcodeUnique(barcode, item.getId());

            Long skuId;
            if (item.getId() != null) {
                DdProductSku old = existingMap.get(item.getId());
                LambdaUpdateWrapper<DdProductSku> updateWrapper = Wrappers.<DdProductSku>lambdaUpdate()
                        .eq(DdProductSku::getId, old.getId())
                        .set(DdProductSku::getSkuCode, skuCode)
                        .set(DdProductSku::getSkuName, skuName)
                        .set(DdProductSku::getBarcode, StringUtils.hasText(barcode) ? barcode : null)
                        .set(DdProductSku::getSpecKey, specKey)
                        .set(DdProductSku::getUnitName, unitName)
                        .set(DdProductSku::getNetWeightG, item.getNetWeightG())
                        .set(DdProductSku::getShelfLifeDays, item.getShelfLifeDays())
                        .set(DdProductSku::getSalePriceCent, item.getSalePriceCent())
                        .set(DdProductSku::getMarketPriceCent, item.getMarketPriceCent())
                        .set(DdProductSku::getStatus, status)
                        .set(DdProductSku::getSortOrder, i)
                        .set(DdProductSku::getUpdateBy, operatorId)
                        .setSql("version = version + 1");
                try {
                    ddProductSkuService.update(updateWrapper);
                } catch (DuplicateKeyException e) {
                    log.warn("修改SKU触发唯一约束冲突, skuId={}, skuCode={}, specKey={}", old.getId(), skuCode, specKey, e);
                    throw new BusinessException("SKU编码、条码或规格组合已存在：" + skuCode);
                }
                skuId = old.getId();
                // 规格组合未变化：保留原规格关联记录，不删除不重建
            } else {
                DdProductSku sku = new DdProductSku();
                sku.setSpuId(spuId);
                sku.setSkuCode(skuCode);
                sku.setSkuName(skuName);
                sku.setBarcode(StringUtils.hasText(barcode) ? barcode : null);
                sku.setSpecKey(specKey);
                sku.setUnitName(unitName);
                sku.setNetWeightG(item.getNetWeightG());
                sku.setShelfLifeDays(item.getShelfLifeDays());
                sku.setSalePriceCent(item.getSalePriceCent());
                sku.setMarketPriceCent(item.getMarketPriceCent());
                sku.setStatus(status);
                sku.setSortOrder(i);
                sku.setVersion(0);
                sku.setIsDelete(0);
                sku.setCreateBy(operatorId);
                sku.setUpdateBy(operatorId);
                try {
                    ddProductSkuService.save(sku);
                } catch (DuplicateKeyException e) {
                    log.warn("新增SKU触发唯一约束冲突, spuId={}, skuCode={}, specKey={}", spuId, skuCode, specKey, e);
                    throw new BusinessException("SKU编码、条码或规格组合已存在：" + skuCode);
                }
                skuId = sku.getId();
                // 新增SKU写入规格关联
                for (Long valueId : valueIds) {
                    DdProductSkuSpec relation = new DdProductSkuSpec();
                    relation.setSpuId(spuId);
                    relation.setSkuId(skuId);
                    relation.setSpecId(specResult.valueIdToSpecId.get(valueId));
                    relation.setSpecValueId(valueId);
                    relation.setIsDelete(0);
                    relation.setCreateBy(operatorId);
                    relation.setUpdateBy(operatorId);
                    ddProductSkuSpecService.save(relation);
                }
            }
            skuImageUrls.put(skuId, normalizeText(item.getImageUrl()));
        }
        return skuImageUrls;
    }

    // ==================== 图片写入 ====================

    private void saveImages(Long spuId, List<String> displayUrls, List<String> detailUrls,
                            Map<Long, String> skuImageUrls, Long operatorId) {
        List<DdProductImage> existing = ddProductImageService.list(
                Wrappers.<DdProductImage>lambdaQuery().eq(DdProductImage::getSpuId, spuId));
        reconcileImages(spuId, IMAGE_TYPE_DISPLAY, null, displayUrls, existing, operatorId);
        reconcileImages(spuId, IMAGE_TYPE_DETAIL, null, detailUrls, existing, operatorId);
        for (Map.Entry<Long, String> entry : skuImageUrls.entrySet()) {
            String url = entry.getValue();
            List<String> urls = StringUtils.hasText(url) ? Collections.singletonList(url) : Collections.emptyList();
            reconcileImages(spuId, IMAGE_TYPE_DISPLAY, entry.getKey(), urls, existing, operatorId);
        }
    }

    /**
     * 按 URL 顺序对齐图片：已存在且仍在使用的图片保留原记录并更新排序，新增的插入，移除的逻辑删除
     */
    private void reconcileImages(Long spuId, int imageType, Long skuId, List<String> urls,
                                 List<DdProductImage> existing, Long operatorId) {
        List<DdProductImage> current = new ArrayList<>();
        for (DdProductImage image : existing) {
            if (Objects.equals(image.getImageType(), imageType) && Objects.equals(image.getSkuId(), skuId)) {
                current.add(image);
            }
        }
        Map<String, DdProductImage> byUrl = new LinkedHashMap<>();
        for (DdProductImage image : current) {
            if (StringUtils.hasText(image.getImageUrl())) {
                byUrl.putIfAbsent(image.getImageUrl(), image);
            }
        }
        Set<Long> keptIds = new HashSet<>();
        for (int i = 0; i < urls.size(); i++) {
            String url = urls.get(i);
            DdProductImage row = byUrl.get(url);
            if (row != null && keptIds.add(row.getId())) {
                if (!Objects.equals(row.getSortOrder(), i)) {
                    DdProductImage update = new DdProductImage();
                    update.setId(row.getId());
                    update.setSortOrder(i);
                    update.setUpdateBy(operatorId);
                    ddProductImageService.updateById(update);
                }
                continue;
            }
            if (row == null) {
                DdProductImage image = new DdProductImage();
                image.setSpuId(spuId);
                image.setSkuId(skuId);
                image.setImageType(imageType);
                image.setImageUrl(url);
                image.setSortOrder(i);
                image.setIsDelete(0);
                image.setCreateBy(operatorId);
                image.setUpdateBy(operatorId);
                ddProductImageService.save(image);
            }
        }
        for (DdProductImage image : current) {
            if (!keptIds.contains(image.getId())) {
                ddProductImageService.update(Wrappers.<DdProductImage>lambdaUpdate()
                        .eq(DdProductImage::getId, image.getId())
                        .set(DdProductImage::getIsDelete, 1)
                        .set(operatorId != null, DdProductImage::getUpdateBy, operatorId)
                        .set(DdProductImage::getUpdateTime, new Date()));
            }
        }
    }

    // ==================== 上架校验（基于数据库现状） ====================

    private void validatePublishable(DdProductSpu spu) {
        DdProductCategory category = spu.getCategoryId() == null ? null : ddProductCategoryService.getById(spu.getCategoryId());
        if (category == null) {
            throw new BusinessException("商品分类不存在或已删除，不能上架");
        }
        if (!Objects.equals(category.getStatus(), CATEGORY_STATUS_ENABLED)) {
            throw new BusinessException("商品分类已停用，不能上架");
        }
        List<DdProductSku> skus = ddProductSkuService.list(
                Wrappers.<DdProductSku>lambdaQuery().eq(DdProductSku::getSpuId, spu.getId()));
        List<DdProductSku> enabledSkus = new ArrayList<>();
        for (DdProductSku sku : skus) {
            if (Objects.equals(sku.getStatus(), SKU_STATUS_ENABLED)) {
                enabledSkus.add(sku);
            }
        }
        if (enabledSkus.isEmpty()) {
            throw new BusinessException("至少需要一个启用中的SKU才能上架");
        }
        for (DdProductSku sku : enabledSkus) {
            if (sku.getSalePriceCent() == null || sku.getSalePriceCent() <= 0) {
                throw new BusinessException("SKU「" + sku.getSkuCode() + "」售价必须大于0，不能上架");
            }
            if (!StringUtils.hasText(sku.getUnitName())) {
                throw new BusinessException("SKU「" + sku.getSkuCode() + "」销售单位不能为空，不能上架");
            }
        }

        List<DdProductSpec> specs = listSpecs(spu.getId());
        List<DdProductSpecValue> values = listSpecValues(specs);
        Map<Long, Long> valueToSpec = new HashMap<>();
        Set<Long> specIdSet = new HashSet<>();
        for (DdProductSpec spec : specs) {
            specIdSet.add(spec.getId());
        }
        for (DdProductSpecValue value : values) {
            valueToSpec.put(value.getId(), value.getSpecId());
        }

        if (specs.isEmpty()) {
            for (DdProductSku sku : enabledSkus) {
                if (!DEFAULT_SPEC_KEY.equals(sku.getSpecKey())) {
                    throw new BusinessException("SKU「" + sku.getSkuCode() + "」规格组合异常，请编辑商品后重试");
                }
                long relationCount = ddProductSkuSpecService.count(Wrappers.<DdProductSkuSpec>lambdaQuery()
                        .eq(DdProductSkuSpec::getSkuId, sku.getId()));
                if (relationCount > 0) {
                    throw new BusinessException("SKU「" + sku.getSkuCode() + "」存在无效规格关联，请编辑商品后重试");
                }
            }
        } else {
            for (DdProductSku sku : enabledSkus) {
                List<DdProductSkuSpec> relations = ddProductSkuSpecService.list(Wrappers.<DdProductSkuSpec>lambdaQuery()
                        .eq(DdProductSkuSpec::getSkuId, sku.getId()));
                if (relations.size() != specs.size()) {
                    throw new BusinessException("SKU「" + sku.getSkuCode() + "」规格关系不完整，请编辑商品后重试");
                }
                Set<Long> coveredSpecIds = new HashSet<>();
                List<Long> valueIds = new ArrayList<>();
                for (DdProductSkuSpec relation : relations) {
                    if (!specIdSet.contains(relation.getSpecId())) {
                        throw new BusinessException("SKU「" + sku.getSkuCode() + "」引用了无效规格，请编辑商品后重试");
                    }
                    if (!coveredSpecIds.add(relation.getSpecId())) {
                        throw new BusinessException("SKU「" + sku.getSkuCode() + "」在同一规格下存在多个规格值，请编辑商品后重试");
                    }
                    Long valueSpecId = valueToSpec.get(relation.getSpecValueId());
                    if (valueSpecId == null || !Objects.equals(valueSpecId, relation.getSpecId())) {
                        throw new BusinessException("SKU「" + sku.getSkuCode() + "」引用了无效规格值，请编辑商品后重试");
                    }
                    valueIds.add(relation.getSpecValueId());
                }
                if (coveredSpecIds.size() != specIdSet.size()) {
                    throw new BusinessException("SKU「" + sku.getSkuCode() + "」规格关系不完整，请编辑商品后重试");
                }
                String expectedSpecKey = buildSpecKeyFromValueIds(valueIds, valueToSpec);
                if (!expectedSpecKey.equals(sku.getSpecKey())) {
                    throw new BusinessException("SKU「" + sku.getSkuCode() + "」规格组合已变化，请编辑商品后重试");
                }
            }
        }

        long displayImageCount = ddProductImageService.count(Wrappers.<DdProductImage>lambdaQuery()
                .eq(DdProductImage::getSpuId, spu.getId())
                .eq(DdProductImage::getImageType, IMAGE_TYPE_DISPLAY)
                .isNull(DdProductImage::getSkuId));
        if (displayImageCount == 0) {
            throw new BusinessException("至少需要一张有效的商品展示图才能上架");
        }
    }

    // ==================== 工具方法 ====================

    /**
     * 构建编辑时的已有SKU及业务引用快照（被引用SKU依赖的规格/规格值集合用于删除与改名保护）
     */
    private SaveContext buildSaveContext(Long spuId) {
        SaveContext ctx = new SaveContext();
        if (spuId == null) {
            return ctx;
        }
        ctx.existingSkus = ddProductSkuService.list(
                Wrappers.<DdProductSku>lambdaQuery().eq(DdProductSku::getSpuId, spuId));
        if (ctx.existingSkus.isEmpty()) {
            return ctx;
        }
        List<Long> skuIds = new ArrayList<>();
        for (DdProductSku sku : ctx.existingSkus) {
            skuIds.add(sku.getId());
        }
        List<DdProductSkuSpec> relations = ddProductSkuSpecService.list(Wrappers.<DdProductSkuSpec>lambdaQuery()
                .in(DdProductSkuSpec::getSkuId, skuIds));
        for (DdProductSkuSpec relation : relations) {
            ctx.relationsBySku.computeIfAbsent(relation.getSkuId(), key -> new ArrayList<>()).add(relation);
        }
        for (DdProductSku sku : ctx.existingSkus) {
            if (ddProductSkuMapper.countBusinessRefs(sku.getId()) <= 0) {
                continue;
            }
            ctx.referencedSkuIds.add(sku.getId());
            for (DdProductSkuSpec relation : ctx.relationsBySku.getOrDefault(sku.getId(), Collections.emptyList())) {
                ctx.protectedSpecIds.add(relation.getSpecId());
                ctx.protectedValueIds.add(relation.getSpecValueId());
            }
        }
        return ctx;
    }

    private List<DdProductSpec> listSpecs(Long spuId) {
        return ddProductSpecService.list(Wrappers.<DdProductSpec>lambdaQuery()
                .eq(DdProductSpec::getSpuId, spuId)
                .orderByAsc(DdProductSpec::getSortOrder)
                .orderByAsc(DdProductSpec::getId));
    }

    private List<DdProductSpecValue> listSpecValues(List<DdProductSpec> specs) {
        if (specs.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> specIds = new ArrayList<>();
        for (DdProductSpec spec : specs) {
            specIds.add(spec.getId());
        }
        return ddProductSpecValueService.list(Wrappers.<DdProductSpecValue>lambdaQuery()
                .in(DdProductSpecValue::getSpecId, specIds)
                .orderByAsc(DdProductSpecValue::getSortOrder)
                .orderByAsc(DdProductSpecValue::getId));
    }

    /**
     * 规范化生成 spec_key：按规格ID升序，格式 specId:specValueId，多个规格用下划线连接；无规格返回 DEFAULT
     */
    private String buildSpecKeyFromValueIds(List<Long> valueIds, Map<Long, Long> valueToSpec) {
        if (valueIds == null || valueIds.isEmpty()) {
            return DEFAULT_SPEC_KEY;
        }
        List<long[]> pairs = new ArrayList<>(valueIds.size());
        for (Long valueId : valueIds) {
            Long specId = valueToSpec.get(valueId);
            if (specId == null) {
                throw new BusinessException("规格值不存在或已删除");
            }
            pairs.add(new long[]{specId, valueId});
        }
        pairs.sort((a, b) -> Long.compare(a[0], b[0]));
        StringBuilder key = new StringBuilder();
        for (long[] pair : pairs) {
            if (key.length() > 0) {
                key.append('_');
            }
            key.append(pair[0]).append(':').append(pair[1]);
        }
        return key.toString();
    }

    /**
     * 根据数据库中已有 SKU 的规格关联生成 spec_key（用于判断规格组合是否发生变化）
     */
    private String buildExistingSpecKey(List<DdProductSkuSpec> relations) {
        if (relations == null || relations.isEmpty()) {
            return DEFAULT_SPEC_KEY;
        }
        List<long[]> pairs = new ArrayList<>(relations.size());
        for (DdProductSkuSpec relation : relations) {
            pairs.add(new long[]{relation.getSpecId(), relation.getSpecValueId()});
        }
        pairs.sort((a, b) -> Long.compare(a[0], b[0]));
        StringBuilder key = new StringBuilder();
        for (long[] pair : pairs) {
            if (key.length() > 0) {
                key.append('_');
            }
            key.append(pair[0]).append(':').append(pair[1]);
        }
        return key.toString();
    }

    /**
     * 查询所选分类及其所有下级分类ID；分类不存在时返回不匹配任何数据的占位ID
     */
    private List<Long> collectCategoryIds(Long categoryId) {
        List<DdProductCategory> all = ddProductCategoryService.selectCategoryList(new DdProductCategory());
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        Set<Long> allIds = new HashSet<>();
        for (DdProductCategory category : all) {
            allIds.add(category.getId());
            Long parentId = category.getParentId() == null ? 0L : category.getParentId();
            childrenMap.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category.getId());
        }
        if (!allIds.contains(categoryId)) {
            return Collections.singletonList(-1L);
        }
        List<Long> result = new ArrayList<>();
        Set<Long> visited = new HashSet<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(categoryId);
        while (!queue.isEmpty()) {
            Long current = queue.poll();
            if (!visited.add(current)) {
                continue;
            }
            result.add(current);
            for (Long childId : childrenMap.getOrDefault(current, Collections.emptyList())) {
                queue.add(childId);
            }
        }
        return result;
    }

    private int safeInt(Integer value, int defaultValue) {
        return value == null ? defaultValue : value;
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * 规格写入结果：clientKey -> 规格值ID，规格值ID -> 规格ID
     */
    private static class SpecWriteResult {
        private final Map<String, Long> clientKeyToValueId = new HashMap<>();
        private final Map<Long, Long> valueIdToSpecId = new HashMap<>();
    }

    /**
     * 编辑保存上下文：已有SKU、规格关联及被业务引用SKU的保护集合
     */
    private static class SaveContext {
        private List<DdProductSku> existingSkus = new ArrayList<>();
        private final Map<Long, List<DdProductSkuSpec>> relationsBySku = new HashMap<>();
        private final Set<Long> referencedSkuIds = new HashSet<>();
        private final Set<Long> protectedSpecIds = new HashSet<>();
        private final Set<Long> protectedValueIds = new HashSet<>();
    }
}
