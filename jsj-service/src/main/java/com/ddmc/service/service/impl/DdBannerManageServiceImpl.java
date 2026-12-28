package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.banner.BannerListQuery;
import com.ddmc.service.dto.banner.BannerListVo;
import com.ddmc.service.dto.banner.BannerSaveCommand;
import com.ddmc.service.dto.banner.BannerStatusCommand;
import com.ddmc.service.dto.banner.BannerTargetOptionVo;
import com.ddmc.service.dto.mall.ConsumerBannerVo;
import com.ddmc.service.mapper.DdBannerMapper;
import com.ddmc.service.model.DdBanner;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.service.IDdBannerManageService;
import com.ddmc.service.service.IDdProductCategoryService;
import com.ddmc.service.service.IDdProductSpuService;
import com.ddmc.service.support.MallCatalogSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 商城轮播图管理服务实现（jsj-service）
 */
@Service
@Slf4j
public class DdBannerManageServiceImpl implements IDdBannerManageService {

    /** 跳转类型：不跳转 */
    private static final int JUMP_NONE = 0;
    /** 跳转类型：商品详情 */
    private static final int JUMP_PRODUCT = 1;
    /** 跳转类型：商品分类 */
    private static final int JUMP_CATEGORY = 2;
    /** 状态：停用 */
    private static final int STATUS_DISABLED = 0;
    /** 状态：启用 */
    private static final int STATUS_ENABLED = 1;
    /** 资源相对路径前缀 */
    private static final String RESOURCE_PREFIX = "/profile/";
    private static final int MAX_TITLE_LENGTH = 128;
    private static final int MAX_IMAGE_URL_LENGTH = 512;
    private static final int MAX_SORT_ORDER = 999999;
    private static final int MAX_KEYWORD_LENGTH = 64;
    private static final int MAX_CATEGORY_OPTION_COUNT = 200;

    @Resource
    private DdBannerMapper ddBannerMapper;
    @Resource
    private IDdProductSpuService ddProductSpuService;
    @Resource
    private IDdProductCategoryService ddProductCategoryService;
    @Resource
    private MallCatalogSupport mallCatalogSupport;

    @Override
    public List<BannerListVo> selectBannerList(BannerListQuery query) {
        List<BannerListVo> list = ddBannerMapper.selectBannerList(query == null ? new BannerListQuery() : query);
        applyTargetValidity(list);
        return list;
    }

    @Override
    public BannerListVo selectBannerDetail(Long id) {
        if (id == null) {
            throw new BusinessException("轮播图ID不能为空");
        }
        BannerListVo detail = ddBannerMapper.selectBannerDetail(id);
        if (detail == null) {
            throw new BusinessException("轮播图不存在或已删除");
        }
        applyTargetValidity(Collections.singletonList(detail));
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long saveBanner(BannerSaveCommand command) {
        if (command == null) {
            throw new BusinessException("轮播图信息不能为空");
        }
        String title = normalizeText(command.getTitle());
        String imageUrl = normalizeText(command.getImageUrl());
        Integer jumpType = command.getJumpType();
        Integer sortOrderInput = command.getSortOrder();
        Integer statusInput = command.getStatus();

        validateTitleAndImage(title, imageUrl);
        if (jumpType == null || (jumpType != JUMP_NONE && jumpType != JUMP_PRODUCT && jumpType != JUMP_CATEGORY)) {
            throw new BusinessException("跳转类型不合法");
        }
        int sortOrder = sortOrderInput == null ? 0 : sortOrderInput;
        if (sortOrder < 0 || sortOrder > MAX_SORT_ORDER) {
            throw new BusinessException("排序值需在0-" + MAX_SORT_ORDER + "之间");
        }
        int status = statusInput == null ? STATUS_ENABLED : statusInput;
        if (status != STATUS_DISABLED && status != STATUS_ENABLED) {
            throw new BusinessException("轮播图状态不合法");
        }

        // 解析并校验跳转目标：不跳转时清空目标；跳转时目标必须存在，启用状态下还需目标有效
        Long targetId = jumpType == JUMP_NONE ? null : command.getTargetId();
        if (jumpType != JUMP_NONE) {
            if (targetId == null) {
                throw new BusinessException("请选择跳转目标");
            }
            validateTargetExists(jumpType, targetId);
            if (status == STATUS_ENABLED) {
                validateTargetValid(jumpType, targetId);
            }
        }

        Date now = new Date();
        Long operatorId = command.getOperatorId();
        if (command.getId() == null) {
            DdBanner entity = new DdBanner();
            entity.setTitle(title);
            entity.setImageUrl(imageUrl);
            entity.setJumpType(jumpType);
            entity.setTargetId(targetId);
            entity.setSortOrder(sortOrder);
            entity.setStatus(status);
            entity.setIsDelete(0);
            entity.setCreateBy(operatorId);
            entity.setUpdateBy(operatorId);
            entity.setCreateTime(now);
            entity.setUpdateTime(now);
            int rows = ddBannerMapper.insert(entity);
            if (rows <= 0 || entity.getId() == null) {
                throw new BusinessException("轮播图新增失败，请重试");
            }
            return entity.getId();
        }

        DdBanner existing = ddBannerMapper.selectById(command.getId());
        if (existing == null) {
            throw new BusinessException("轮播图不存在或已删除");
        }
        int rows = ddBannerMapper.update(null, Wrappers.<DdBanner>lambdaUpdate()
                .eq(DdBanner::getId, existing.getId())
                .set(DdBanner::getTitle, title)
                .set(DdBanner::getImageUrl, imageUrl)
                .set(DdBanner::getJumpType, jumpType)
                .set(DdBanner::getTargetId, targetId)
                .set(DdBanner::getSortOrder, sortOrder)
                .set(DdBanner::getStatus, status)
                .set(DdBanner::getUpdateBy, operatorId)
                .set(DdBanner::getUpdateTime, now));
        if (rows <= 0) {
            throw new BusinessException("轮播图更新失败，请重试");
        }
        return existing.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(BannerStatusCommand command) {
        if (command == null || command.getId() == null) {
            throw new BusinessException("轮播图ID不能为空");
        }
        Integer status = command.getStatus();
        if (status == null || (status != STATUS_DISABLED && status != STATUS_ENABLED)) {
            throw new BusinessException("轮播图状态不合法");
        }
        DdBanner existing = ddBannerMapper.selectById(command.getId());
        if (existing == null) {
            throw new BusinessException("轮播图不存在或已删除");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return true;
        }
        if (status == STATUS_ENABLED) {
            // 启用前必须校验跳转目标有效性，避免消费者端展示跳转失效的轮播图
            int jumpType = existing.getJumpType() == null ? JUMP_NONE : existing.getJumpType();
            if (jumpType == JUMP_PRODUCT || jumpType == JUMP_CATEGORY) {
                if (existing.getTargetId() == null) {
                    throw new BusinessException("该轮播图未配置跳转目标，无法启用");
                }
                validateTargetValid(jumpType, existing.getTargetId());
            }
        }
        int rows = ddBannerMapper.update(null, Wrappers.<DdBanner>lambdaUpdate()
                .eq(DdBanner::getId, existing.getId())
                .set(DdBanner::getStatus, status)
                .set(DdBanner::getUpdateBy, command.getOperatorId())
                .set(DdBanner::getUpdateTime, new Date()));
        if (rows <= 0) {
            throw new BusinessException("轮播图状态更新失败，请重试");
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteBanner(Long id, Long operatorId) {
        if (id == null) {
            throw new BusinessException("轮播图ID不能为空");
        }
        DdBanner existing = ddBannerMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException("轮播图不存在或已删除");
        }
        // 逻辑删除：@TableLogic 字段置 1，同时记录操作人与更新时间
        int rows = ddBannerMapper.update(null, Wrappers.<DdBanner>lambdaUpdate()
                .eq(DdBanner::getId, id)
                .set(DdBanner::getIsDelete, 1)
                .set(DdBanner::getUpdateBy, operatorId)
                .set(DdBanner::getUpdateTime, new Date()));
        if (rows <= 0) {
            throw new BusinessException("轮播图删除失败，请重试");
        }
        return true;
    }

    @Override
    public List<ConsumerBannerVo> selectConsumerBanners() {
        List<ConsumerBannerVo> list = ddBannerMapper.selectConsumerBanners();
        if (list == null || list.isEmpty()) {
            return new ArrayList<>();
        }
        // 与商城商品/分类可见性使用同一套规则过滤：0不跳转直接展示；商品需可见；分类需可见；目标缺失或类型非法不展示
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        List<Long> productTargetIds = new ArrayList<>();
        for (ConsumerBannerVo banner : list) {
            if (Objects.equals(banner.getJumpType(), JUMP_PRODUCT) && banner.getTargetId() != null) {
                productTargetIds.add(banner.getTargetId());
            }
        }
        Set<Long> visibleProductIds = mallCatalogSupport.loadVisibleProductIds(productTargetIds, validCategories);
        List<ConsumerBannerVo> result = new ArrayList<>();
        for (ConsumerBannerVo banner : list) {
            if (isTargetVisible(banner.getJumpType(), banner.getTargetId(), validCategories, visibleProductIds)) {
                result.add(banner);
            }
        }
        return result;
    }

    @Override
    public List<BannerTargetOptionVo> selectProductTargetOptions(String keyword) {
        String kw = normalizeText(keyword);
        if (kw.length() > MAX_KEYWORD_LENGTH) {
            kw = kw.substring(0, MAX_KEYWORD_LENGTH);
        }
        // 与商城商品可见性统一：有效分类集合 + 未删除 + 已上架 + 存在启用SKU
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        if (validCategories.isEmpty()) {
            return new ArrayList<>();
        }
        List<BannerTargetOptionVo> list = ddBannerMapper.selectProductTargetOptions(
                kw.isEmpty() ? null : kw, new ArrayList<>(validCategories.keySet()));
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public List<BannerTargetOptionVo> selectCategoryTargetOptions() {
        // 与商城分类可见性统一：仅启用且所有上级分类均启用的分类
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        List<BannerTargetOptionVo> list = new ArrayList<>();
        for (DdProductCategory category : validCategories.values()) {
            if (list.size() >= MAX_CATEGORY_OPTION_COUNT) {
                break;
            }
            BannerTargetOptionVo option = new BannerTargetOptionVo();
            option.setId(category.getId());
            option.setName(category.getCategoryName());
            option.setCode(category.getCategoryCode());
            list.add(option);
        }
        return list;
    }

    // ==================== 私有校验 ====================

    private void validateTitleAndImage(String title, String imageUrl) {
        if (!StringUtils.hasText(title)) {
            throw new BusinessException("轮播图标题不能为空");
        }
        if (title.length() > MAX_TITLE_LENGTH) {
            throw new BusinessException("轮播图标题长度不能超过" + MAX_TITLE_LENGTH + "个字符");
        }
        if (!StringUtils.hasText(imageUrl)) {
            throw new BusinessException("请上传轮播图图片");
        }
        if (imageUrl.length() > MAX_IMAGE_URL_LENGTH) {
            throw new BusinessException("图片路径长度不能超过" + MAX_IMAGE_URL_LENGTH + "个字符");
        }
        // 仅允许管理端上传后返回的相对访问路径（/profile/upload/...），禁止外链、目录穿越与查询/锚点片段
        if (!imageUrl.startsWith(RESOURCE_PREFIX + "upload/") || imageUrl.contains("..") || imageUrl.contains("\\")
                || imageUrl.contains("?") || imageUrl.contains("#")) {
            throw new BusinessException("图片路径不合法，请通过图片上传组件重新上传");
        }
    }

    /**
     * 校验跳转目标存在（未删除）：停用状态仅要求目标存在，启用状态需进一步校验目标有效性
     */
    private void validateTargetExists(int jumpType, Long targetId) {
        if (jumpType == JUMP_PRODUCT) {
            DdProductSpu spu = ddProductSpuService.getById(targetId);
            if (spu == null) {
                throw new BusinessException("跳转商品不存在或已删除");
            }
        } else if (jumpType == JUMP_CATEGORY) {
            DdProductCategory category = ddProductCategoryService.getById(targetId);
            if (category == null) {
                throw new BusinessException("跳转分类不存在或已删除");
            }
        }
    }

    /**
     * 校验跳转目标有效：与商城商品/分类可见性规则完全一致
     * （商品需未删除、已上架、所属分类可见且存在启用SKU；分类需未删除、启用且所有上级分类均启用）
     */
    private void validateTargetValid(int jumpType, Long targetId) {
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        if (jumpType == JUMP_PRODUCT) {
            if (!mallCatalogSupport.isProductVisible(targetId, validCategories)) {
                throw new BusinessException("跳转商品不可用（已下架、已删除、所属分类已停用或缺少启用SKU），请更换跳转目标");
            }
        } else if (jumpType == JUMP_CATEGORY) {
            if (!mallCatalogSupport.isCategoryVisible(targetId, validCategories)) {
                throw new BusinessException("跳转分类已停用、已删除或上级分类已停用，无法启用轮播图");
            }
        }
    }

    /**
     * 按统一可见性规则回填轮播图列表/详情的跳转目标有效性
     */
    private void applyTargetValidity(List<BannerListVo> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        List<Long> productTargetIds = new ArrayList<>();
        for (BannerListVo row : rows) {
            if (Objects.equals(row.getJumpType(), JUMP_PRODUCT) && row.getTargetId() != null) {
                productTargetIds.add(row.getTargetId());
            }
        }
        Set<Long> visibleProductIds = mallCatalogSupport.loadVisibleProductIds(productTargetIds, validCategories);
        for (BannerListVo row : rows) {
            row.setTargetValid(isTargetVisible(row.getJumpType(), row.getTargetId(), validCategories, visibleProductIds));
        }
    }

    private boolean isTargetVisible(Integer jumpType, Long targetId,
                                    Map<Long, DdProductCategory> validCategories, Set<Long> visibleProductIds) {
        if (jumpType == null) {
            return false;
        }
        if (jumpType == JUMP_NONE) {
            return true;
        }
        if (targetId == null) {
            return false;
        }
        if (jumpType == JUMP_PRODUCT) {
            return visibleProductIds.contains(targetId);
        }
        if (jumpType == JUMP_CATEGORY) {
            return mallCatalogSupport.isCategoryVisible(targetId, validCategories);
        }
        return false;
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
