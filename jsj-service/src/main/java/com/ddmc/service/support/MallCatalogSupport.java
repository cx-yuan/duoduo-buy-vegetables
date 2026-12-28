package com.ddmc.service.support;

import com.ddmc.service.dto.mall.MallCategoryVo;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.service.IDdProductCategoryService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 商城商品/分类可见性统一规则（轮播图目标有效性与消费者端商城展示共用）
 *
 * <p>规则：</p>
 * <ul>
 *     <li>分类可见：未删除、启用，且所有上级分类均未删除且启用</li>
 *     <li>商品可见：未删除、已上架（publish_status = 1）、所属分类可见，且存在未删除且启用的 SKU</li>
 * </ul>
 */
@Component
public class MallCatalogSupport {

    /** 分类状态：启用 */
    private static final int CATEGORY_STATUS_ENABLED = 1;

    @Resource
    private IDdProductCategoryService ddProductCategoryService;
    @Resource
    private DdProductSpuMapper ddProductSpuMapper;

    /**
     * 加载全部未删除分类并筛选有效分类（自身启用且所有上级分类均启用），保持排序顺序
     */
    public Map<Long, DdProductCategory> loadValidCategories() {
        List<DdProductCategory> all = ddProductCategoryService.selectCategoryList(new DdProductCategory());
        if (all == null || all.isEmpty()) {
            return new LinkedHashMap<>();
        }
        Map<Long, DdProductCategory> byId = new HashMap<>(all.size());
        for (DdProductCategory category : all) {
            byId.put(category.getId(), category);
        }
        Map<Long, Boolean> memo = new HashMap<>(all.size());
        Map<Long, DdProductCategory> valid = new LinkedHashMap<>();
        for (DdProductCategory category : all) {
            if (isCategoryChainValid(category, byId, memo, new HashSet<>())) {
                valid.put(category.getId(), category);
            }
        }
        return valid;
    }

    /**
     * 判断分类是否可见（存在且自身与所有上级分类均启用）
     */
    public boolean isCategoryVisible(Long categoryId, Map<Long, DdProductCategory> validCategories) {
        return categoryId != null && validCategories != null && validCategories.containsKey(categoryId);
    }

    /**
     * 收集指定分类及其全部有效下级分类ID
     */
    public List<Long> collectCategoryAndDescendants(Long categoryId, Map<Long, DdProductCategory> validCategories) {
        if (categoryId == null || validCategories == null || !validCategories.containsKey(categoryId)) {
            return new ArrayList<>();
        }
        Map<Long, List<Long>> childrenMap = new HashMap<>();
        for (DdProductCategory category : validCategories.values()) {
            Long parentId = category.getParentId() == null ? 0L : category.getParentId();
            childrenMap.computeIfAbsent(parentId, key -> new ArrayList<>()).add(category.getId());
        }
        List<Long> result = new ArrayList<>();
        Deque<Long> queue = new ArrayDeque<>();
        queue.add(categoryId);
        Set<Long> visited = new HashSet<>();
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

    /**
     * 构建有效分类树
     */
    public List<MallCategoryVo> buildCategoryTree(Map<Long, DdProductCategory> validCategories) {
        if (validCategories == null || validCategories.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, MallCategoryVo> voMap = new LinkedHashMap<>();
        for (DdProductCategory category : validCategories.values()) {
            MallCategoryVo vo = new MallCategoryVo();
            vo.setId(category.getId());
            vo.setParentId(category.getParentId());
            vo.setCategoryName(category.getCategoryName());
            vo.setIconUrl(category.getIconUrl());
            vo.setSortOrder(category.getSortOrder());
            voMap.put(category.getId(), vo);
        }
        List<MallCategoryVo> roots = new ArrayList<>();
        for (MallCategoryVo vo : voMap.values()) {
            Long parentId = vo.getParentId() == null ? 0L : vo.getParentId();
            if (parentId == 0L) {
                roots.add(vo);
                continue;
            }
            MallCategoryVo parent = voMap.get(parentId);
            if (parent != null) {
                parent.getChildren().add(vo);
            }
        }
        return roots;
    }

    /**
     * 批量查询可见商品ID（未删除、已上架、所属分类可见且存在启用SKU）
     */
    public Set<Long> loadVisibleProductIds(Collection<Long> spuIds, Map<Long, DdProductCategory> validCategories) {
        if (spuIds == null || spuIds.isEmpty() || validCategories == null || validCategories.isEmpty()) {
            return new HashSet<>();
        }
        List<Long> ids = new ArrayList<>(new HashSet<>(spuIds));
        List<Long> categoryIds = new ArrayList<>(validCategories.keySet());
        List<Long> visibleIds = ddProductSpuMapper.selectVisibleIdsByIds(ids, categoryIds);
        if (visibleIds == null || visibleIds.isEmpty()) {
            return new HashSet<>();
        }
        return new HashSet<>(visibleIds);
    }

    /**
     * 判断单个商品是否可见（与商城列表/详情可见性规则一致）
     */
    public boolean isProductVisible(Long spuId, Map<Long, DdProductCategory> validCategories) {
        if (spuId == null) {
            return false;
        }
        return !loadVisibleProductIds(Collections.singletonList(spuId), validCategories).isEmpty();
    }

    private boolean isCategoryChainValid(DdProductCategory category, Map<Long, DdProductCategory> byId,
                                         Map<Long, Boolean> memo, Set<Long> visiting) {
        if (category == null) {
            return false;
        }
        Boolean cached = memo.get(category.getId());
        if (cached != null) {
            return cached;
        }
        if (!visiting.add(category.getId())) {
            // 防御性处理：分类数据出现循环引用时按无效处理
            memo.put(category.getId(), false);
            return false;
        }
        boolean valid = Objects.equals(category.getStatus(), CATEGORY_STATUS_ENABLED);
        if (valid) {
            Long parentId = category.getParentId() == null ? 0L : category.getParentId();
            if (parentId != 0L) {
                DdProductCategory parent = byId.get(parentId);
                valid = parent != null && isCategoryChainValid(parent, byId, memo, visiting);
            }
        }
        visiting.remove(category.getId());
        memo.put(category.getId(), valid);
        return valid;
    }
}
