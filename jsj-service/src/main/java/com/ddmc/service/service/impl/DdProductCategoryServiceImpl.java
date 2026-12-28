package com.ddmc.service.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.DdProductCategoryDto;
import com.ddmc.service.mapper.DdProductCategoryMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.service.IDdProductCategoryService;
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
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;


/**
 * 商品分类表 Service 实现（jsj-service）
 *
 * <p>业务不变量：</p>
 * <ul>
 *     <li>parentId = 0 表示根分类，父分类必须存在且未删除</li>
 *     <li>分类编码全局唯一（含已删除数据占用的编码）</li>
 *     <li>同级分类名称唯一（含已删除数据占用的名称）</li>
 *     <li>父分类不能是自身或自身的下级分类，避免循环关联</li>
 *     <li>停用分类时不允许存在启用中的子分类、已上架商品</li>
 *     <li>启用或移动分类时父分类必须处于启用状态</li>
 *     <li>删除采用逻辑删除，存在未删除子分类或关联商品时禁止删除</li>
 * </ul>
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductCategoryServiceImpl extends ServiceImpl<DdProductCategoryMapper, DdProductCategory> implements IDdProductCategoryService {

    /** 根分类的父ID */
    private static final Long ROOT_PARENT_ID = 0L;
    /** 停用 */
    private static final int STATUS_DISABLED = 0;
    /** 启用 */
    private static final int STATUS_ENABLED = 1;
    private static final int MAX_CODE_LENGTH = 64;
    private static final int MAX_NAME_LENGTH = 64;
    private static final int MAX_ICON_LENGTH = 512;
    /** 分类编码允许的字符：字母、数字、下划线、中划线 */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");

    @Resource
    private DdProductSpuMapper ddProductSpuMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long addOrUpdate(DdProductCategoryDto ddProductCategoryDto) {
        if (ddProductCategoryDto == null) {
            throw new BusinessException("分类信息不能为空");
        }
        if (ddProductCategoryDto.getId() == null) {
            return createCategory(ddProductCategoryDto);
        }
        updateCategory(ddProductCategoryDto);
        return ddProductCategoryDto.getId();
    }

    @Override
    public List<DdProductCategory> selectCategoryList(DdProductCategory query) {
        LambdaQueryWrapper<DdProductCategory> wrapper = Wrappers.lambdaQuery();
        if (query != null) {
            if (StringUtils.hasText(query.getCategoryName())) {
                wrapper.like(DdProductCategory::getCategoryName, query.getCategoryName().trim());
            }
            if (query.getStatus() != null) {
                wrapper.eq(DdProductCategory::getStatus, query.getStatus());
            }
            if (query.getParentId() != null) {
                wrapper.eq(DdProductCategory::getParentId, query.getParentId());
            }
        }
        wrapper.orderByAsc(DdProductCategory::getSortOrder).orderByAsc(DdProductCategory::getId);
        return list(wrapper);
    }

    @Override
    public List<DdProductCategory> selectParentCandidateList(Long id) {
        List<DdProductCategory> all = selectCategoryList(new DdProductCategory());
        if (id == null) {
            return all;
        }
        Set<Long> excludedIds = new HashSet<>();
        excludedIds.add(id);

        Map<Long, List<Long>> childrenMap = new HashMap<>(all.size());
        for (DdProductCategory category : all) {
            Long parentId = normalizeParentId(category.getParentId());
            childrenMap.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category.getId());
        }
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(id);
        while (!queue.isEmpty()) {
            Long current = queue.poll();
            for (Long childId : childrenMap.getOrDefault(current, Collections.emptyList())) {
                if (excludedIds.add(childId)) {
                    queue.add(childId);
                }
            }
        }
        List<DdProductCategory> result = new ArrayList<>(all.size());
        for (DdProductCategory category : all) {
            if (!excludedIds.contains(category.getId())) {
                result.add(category);
            }
        }
        return result;
    }

    @Override
    public DdProductCategory selectCategoryDetail(Long id) {
        if (id == null) {
            throw new BusinessException("分类ID不能为空");
        }
        DdProductCategory category = getById(id);
        if (category == null) {
            throw new BusinessException("分类不存在或已删除");
        }
        return category;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(Long id, Integer status, Long operatorId) {
        if (id == null) {
            throw new BusinessException("分类ID不能为空");
        }
        if (status == null || (status != STATUS_DISABLED && status != STATUS_ENABLED)) {
            throw new BusinessException("分类状态不合法");
        }
        DdProductCategory existing = baseMapper.lockById(id);
        if (existing == null) {
            throw new BusinessException("分类不存在或已删除");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return true;
        }
        validateStatusChange(existing, status);
        if (status == STATUS_ENABLED) {
            Long parentId = normalizeParentId(existing.getParentId());
            if (!ROOT_PARENT_ID.equals(parentId)) {
                DdProductCategory parent = getById(parentId);
                if (parent == null) {
                    throw new BusinessException("父分类不存在或已删除，无法启用该分类");
                }
                if (!Objects.equals(parent.getStatus(), STATUS_ENABLED)) {
                    throw new BusinessException("父分类已停用，请先启用父分类");
                }
            }
        }
        DdProductCategory update = new DdProductCategory();
        update.setId(id);
        update.setStatus(status);
        update.setUpdateBy(operatorId);
        return updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteCategory(Long id, Long operatorId) {
        if (id == null) {
            throw new BusinessException("分类ID不能为空");
        }
        DdProductCategory existing = baseMapper.lockById(id);
        if (existing == null) {
            throw new BusinessException("分类不存在或已删除");
        }
        long childCount = count(Wrappers.<DdProductCategory>lambdaQuery()
                .eq(DdProductCategory::getParentId, id));
        if (childCount > 0) {
            throw new BusinessException("存在未删除的子分类，不允许删除");
        }
        long productCount = ddProductSpuMapper.countByCategoryId(id);
        if (productCount > 0) {
            throw new BusinessException("该分类下存在关联商品，不允许删除");
        }
        // 逻辑删除：@TableLogic 字段置 1，同时记录操作人与更新时间
        return update(Wrappers.<DdProductCategory>lambdaUpdate()
                .eq(DdProductCategory::getId, id)
                .set(DdProductCategory::getIsDelete, 1)
                .set(operatorId != null, DdProductCategory::getUpdateBy, operatorId)
                .set(DdProductCategory::getUpdateTime, new Date()));
    }

    // ==================== 私有方法 ====================

    /**
     * 新增分类
     */
    private Long createCategory(DdProductCategoryDto dto) {
        Long parentId = normalizeParentId(dto.getParentId());
        String categoryCode = normalizeText(dto.getCategoryCode());
        String categoryName = normalizeText(dto.getCategoryName());
        String iconUrl = normalizeText(dto.getIconUrl());
        int sortOrder = dto.getSortOrder() == null ? 0 : dto.getSortOrder();
        int status = dto.getStatus() == null ? STATUS_ENABLED : dto.getStatus();

        validateFields(categoryCode, categoryName, iconUrl, sortOrder, status);
        validateParentEnabledForCreate(parentId);
        checkCategoryCodeUnique(categoryCode, null);
        checkCategoryNameUnique(parentId, categoryName, null);

        DdProductCategory entity = new DdProductCategory();
        entity.setParentId(parentId);
        entity.setCategoryCode(categoryCode);
        entity.setCategoryName(categoryName);
        entity.setIconUrl(iconUrl);
        entity.setSortOrder(sortOrder);
        entity.setStatus(status);
        entity.setIsDelete(0);
        entity.setCreateBy(dto.getCreateBy());
        entity.setUpdateBy(dto.getCreateBy());
        try {
            save(entity);
        } catch (DuplicateKeyException e) {
            log.warn("新增商品分类触发唯一约束冲突, categoryCode={}, parentId={}, categoryName={}", categoryCode, parentId, categoryName, e);
            throw new BusinessException("分类编码或同级分类名称已存在，请检查后重试");
        }
        return entity.getId();
    }

    /**
     * 修改分类
     */
    private void updateCategory(DdProductCategoryDto dto) {
        DdProductCategory existing = baseMapper.lockById(dto.getId());
        if (existing == null) {
            throw new BusinessException("分类不存在或已删除");
        }
        Long parentId = normalizeParentId(dto.getParentId());
        String categoryCode = normalizeText(dto.getCategoryCode());
        String categoryName = normalizeText(dto.getCategoryName());
        String iconUrl = normalizeText(dto.getIconUrl());
        int sortOrder = dto.getSortOrder() == null
                ? (existing.getSortOrder() == null ? 0 : existing.getSortOrder())
                : dto.getSortOrder();
        int status = dto.getStatus() == null
                ? (existing.getStatus() == null ? STATUS_ENABLED : existing.getStatus())
                : dto.getStatus();

        validateFields(categoryCode, categoryName, iconUrl, sortOrder, status);

        boolean parentChanged = !Objects.equals(parentId, existing.getParentId());
        if (parentChanged && !ROOT_PARENT_ID.equals(parentId)) {
            if (Objects.equals(parentId, existing.getId())) {
                throw new BusinessException("不能选择自身作为父分类");
            }
            DdProductCategory parent = getById(parentId);
            if (parent == null) {
                throw new BusinessException("父分类不存在或已删除");
            }
            checkNotDescendant(existing.getId(), parentId);
        }

        // 启用状态（含移动到新父分类）时，父分类必须存在且启用
        if (status == STATUS_ENABLED && !ROOT_PARENT_ID.equals(parentId)) {
            DdProductCategory parent = getById(parentId);
            if (parent == null) {
                throw new BusinessException("父分类不存在或已删除");
            }
            if (!Objects.equals(parent.getStatus(), STATUS_ENABLED)) {
                throw new BusinessException("父分类已停用，不允许启用或移动到该分类下");
            }
        }

        // 状态发生变化时执行状态流转校验
        if (!Objects.equals(existing.getStatus(), status)) {
            validateStatusChange(existing, status);
        }

        checkCategoryCodeUnique(categoryCode, existing.getId());
        checkCategoryNameUnique(parentId, categoryName, existing.getId());

        DdProductCategory update = new DdProductCategory();
        update.setId(existing.getId());
        update.setParentId(parentId);
        update.setCategoryCode(categoryCode);
        update.setCategoryName(categoryName);
        update.setIconUrl(iconUrl);
        update.setSortOrder(sortOrder);
        update.setStatus(status);
        update.setUpdateBy(dto.getUpdateBy());
        try {
            updateById(update);
        } catch (DuplicateKeyException e) {
            log.warn("修改商品分类触发唯一约束冲突, id={}, categoryCode={}, parentId={}, categoryName={}",
                    existing.getId(), categoryCode, parentId, categoryName, e);
            throw new BusinessException("分类编码或同级分类名称已存在，请检查后重试");
        }
    }

    /**
     * 字段基础校验
     */
    private void validateFields(String categoryCode, String categoryName, String iconUrl, int sortOrder, int status) {
        if (!StringUtils.hasText(categoryCode)) {
            throw new BusinessException("分类编码不能为空");
        }
        if (categoryCode.length() > MAX_CODE_LENGTH) {
            throw new BusinessException("分类编码长度不能超过" + MAX_CODE_LENGTH + "个字符");
        }
        if (!CODE_PATTERN.matcher(categoryCode).matches()) {
            throw new BusinessException("分类编码只能包含字母、数字、下划线和中划线");
        }
        if (!StringUtils.hasText(categoryName)) {
            throw new BusinessException("分类名称不能为空");
        }
        if (categoryName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("分类名称长度不能超过" + MAX_NAME_LENGTH + "个字符");
        }
        if (iconUrl.length() > MAX_ICON_LENGTH) {
            throw new BusinessException("分类图标路径长度不能超过" + MAX_ICON_LENGTH + "个字符");
        }
        if (sortOrder < 0) {
            throw new BusinessException("排序值不能小于0");
        }
        if (status != STATUS_DISABLED && status != STATUS_ENABLED) {
            throw new BusinessException("分类状态不合法");
        }
    }

    /**
     * 新增子分类时校验父分类存在且处于启用状态
     */
    private void validateParentEnabledForCreate(Long parentId) {
        if (ROOT_PARENT_ID.equals(parentId)) {
            return;
        }
        DdProductCategory parent = getById(parentId);
        if (parent == null) {
            throw new BusinessException("父分类不存在或已删除");
        }
        if (!Objects.equals(parent.getStatus(), STATUS_ENABLED)) {
            throw new BusinessException("父分类已停用，不允许新增子分类");
        }
    }

    /**
     * 校验状态流转：停用分类时不允许存在启用中的子分类、已上架商品
     */
    private void validateStatusChange(DdProductCategory existing, int newStatus) {
        if (newStatus != STATUS_DISABLED) {
            return;
        }
        long enabledChildCount = count(Wrappers.<DdProductCategory>lambdaQuery()
                .eq(DdProductCategory::getParentId, existing.getId())
                .eq(DdProductCategory::getStatus, STATUS_ENABLED));
        if (enabledChildCount > 0) {
            throw new BusinessException("存在启用中的子分类，请先停用子分类");
        }
        long onlineProductCount = ddProductSpuMapper.countOnlineByCategoryId(existing.getId());
        if (onlineProductCount > 0) {
            throw new BusinessException("该分类下存在已上架商品，不允许停用");
        }
    }

    /**
     * 校验分类编码唯一（含已删除数据占用的编码）
     */
    private void checkCategoryCodeUnique(String categoryCode, Long excludeId) {
        long activeCount = count(Wrappers.<DdProductCategory>lambdaQuery()
                .eq(DdProductCategory::getCategoryCode, categoryCode)
                .ne(excludeId != null, DdProductCategory::getId, excludeId));
        if (activeCount > 0) {
            throw new BusinessException("分类编码已存在：" + categoryCode);
        }
        if (baseMapper.countByCodeIgnoreDelete(categoryCode, excludeId) > 0) {
            throw new BusinessException("分类编码已被已删除的分类占用，请更换分类编码");
        }
    }

    /**
     * 校验同级分类名称唯一（含已删除数据占用的名称）
     */
    private void checkCategoryNameUnique(Long parentId, String categoryName, Long excludeId) {
        long activeCount = count(Wrappers.<DdProductCategory>lambdaQuery()
                .eq(DdProductCategory::getParentId, parentId)
                .eq(DdProductCategory::getCategoryName, categoryName)
                .ne(excludeId != null, DdProductCategory::getId, excludeId));
        if (activeCount > 0) {
            throw new BusinessException("同级分类下已存在同名分类：" + categoryName);
        }
        if (baseMapper.countByParentAndNameIgnoreDelete(parentId, categoryName, excludeId) > 0) {
            throw new BusinessException("同级分类名称已被已删除的分类占用，请更换分类名称");
        }
    }

    /**
     * 校验新的父分类不是当前分类的下级（沿父链向上查找，遇到当前分类即存在循环）
     */
    private void checkNotDescendant(Long id, Long newParentId) {
        List<DdProductCategory> all = list();
        Map<Long, Long> parentMap = new HashMap<>(all.size());
        for (DdProductCategory category : all) {
            parentMap.put(category.getId(), normalizeParentId(category.getParentId()));
        }
        Long cursor = newParentId;
        int depth = 0;
        int maxDepth = all.size() + 1;
        while (cursor != null && !ROOT_PARENT_ID.equals(cursor)) {
            if (Objects.equals(cursor, id)) {
                throw new BusinessException("不能选择自身或下级分类作为父分类");
            }
            if (++depth > maxDepth) {
                // 防御历史脏数据成环导致死循环
                throw new BusinessException("分类层级数据存在异常，请联系管理员");
            }
            cursor = parentMap.get(cursor);
        }
    }

    private Long normalizeParentId(Long parentId) {
        return parentId == null ? ROOT_PARENT_ID : parentId;
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
