package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.favorite.FavoriteListVo;
import com.ddmc.service.dto.favorite.FavoritePageVo;
import com.ddmc.service.mapper.DdProductFavoriteMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.model.DdProductFavorite;
import com.ddmc.service.model.User;
import com.ddmc.service.service.IFavoriteService;
import com.ddmc.service.support.MallCatalogSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 消费者商品收藏服务实现（jsj-service）
 *
 * <p>并发控制：同一用户的收藏写操作先锁定用户行，串行化同一用户的并发收藏/取消，
 * 并由 dd_product_favorite(user_id, spu_id) 唯一索引兜底，避免产生重复记录。</p>
 */
@Service
@Slf4j
public class FavoriteServiceImpl implements IFavoriteService {

    /** 用户状态：正常 */
    private static final int USER_STATUS_NORMAL = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 50;

    @Resource
    private UserMapper userMapper;
    @Resource
    private DdProductFavoriteMapper favoriteMapper;
    @Resource
    private MallCatalogSupport mallCatalogSupport;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addFavorite(Long userId, Long spuId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (spuId == null) {
            throw new BusinessException("商品ID不能为空");
        }
        requireActiveUserForUpdate(userId);

        // 仅允许收藏商城可见商品（未删除、已上架、所属分类有效且存在启用SKU）
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        if (!mallCatalogSupport.isProductVisible(spuId, validCategories)) {
            throw new BusinessException("商品已下架或不存在，无法收藏");
        }

        DdProductFavorite existing = favoriteMapper.selectByUserAndSpu(userId, spuId);
        Date now = new Date();
        if (existing != null) {
            if (Objects.equals(existing.getIsDelete(), 0)) {
                // 已收藏：幂等返回
                return true;
            }
            // 取消收藏后重新收藏：恢复原记录（保留原ID与创建时间），避免唯一索引冲突
            int rows = favoriteMapper.restoreFavorite(existing.getId(), userId, now);
            if (rows <= 0) {
                throw new BusinessException("收藏失败，请重试");
            }
            return true;
        }

        DdProductFavorite entity = new DdProductFavorite();
        entity.setUserId(userId);
        entity.setSpuId(spuId);
        entity.setIsDelete(0);
        entity.setCreateBy(userId);
        entity.setUpdateBy(userId);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        try {
            int rows = favoriteMapper.insert(entity);
            if (rows <= 0 || entity.getId() == null) {
                throw new BusinessException("收藏失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            // 并发兜底：唯一索引冲突时恢复已有记录
            log.warn("并发收藏触发唯一约束冲突, userId={}, spuId={}", userId, spuId, e);
            DdProductFavorite concurrent = favoriteMapper.selectByUserAndSpu(userId, spuId);
            if (concurrent == null) {
                throw new BusinessException("收藏失败，请重试");
            }
            int rows = favoriteMapper.restoreFavorite(concurrent.getId(), userId, now);
            if (rows <= 0) {
                throw new BusinessException("收藏失败，请重试");
            }
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean cancelFavorite(Long userId, Long spuId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (spuId == null) {
            throw new BusinessException("商品ID不能为空");
        }
        requireActiveUserForUpdate(userId);
        Date now = new Date();
        // 幂等取消：记录不存在或已取消均视为成功；仅将未删除记录置为逻辑删除
        favoriteMapper.update(null, Wrappers.<DdProductFavorite>lambdaUpdate()
                .eq(DdProductFavorite::getUserId, userId)
                .eq(DdProductFavorite::getSpuId, spuId)
                .set(DdProductFavorite::getIsDelete, 1)
                .set(DdProductFavorite::getUpdateBy, userId)
                .set(DdProductFavorite::getUpdateTime, now));
        return true;
    }

    @Override
    public boolean isFavorited(Long userId, Long spuId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (spuId == null) {
            return false;
        }
        return favoriteMapper.selectCount(Wrappers.<DdProductFavorite>lambdaQuery()
                .eq(DdProductFavorite::getUserId, userId)
                .eq(DdProductFavorite::getSpuId, spuId)) > 0;
    }

    @Override
    public FavoritePageVo selectMyFavorites(Long userId, Integer pageNumInput, Integer pageSizeInput) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        int pageNum = pageNumInput == null || pageNumInput < 1 ? 1 : pageNumInput;
        int pageSize = pageSizeInput == null || pageSizeInput < 1 ? DEFAULT_PAGE_SIZE : pageSizeInput;
        if (pageSize > MAX_PAGE_SIZE) {
            pageSize = MAX_PAGE_SIZE;
        }
        Page<FavoriteListVo> page = new Page<>(pageNum, pageSize);
        page.setOptimizeCountSql(false);
        IPage<FavoriteListVo> result = favoriteMapper.selectFavoritePage(page, userId);

        FavoritePageVo vo = new FavoritePageVo();
        List<FavoriteListVo> records = result == null || result.getRecords() == null
                ? new ArrayList<>() : result.getRecords();
        if (!records.isEmpty()) {
            List<Long> spuIds = new ArrayList<>();
            for (FavoriteListVo record : records) {
                if (record.getSpuId() != null) {
                    spuIds.add(record.getSpuId());
                }
            }
            // 与商城商品使用同一可见性规则判断收藏商品当前是否可售
            Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
            Set<Long> visibleProductIds = mallCatalogSupport.loadVisibleProductIds(spuIds, validCategories);
            for (FavoriteListVo record : records) {
                record.setAvailable(record.getSpuId() != null && visibleProductIds.contains(record.getSpuId()));
                if (record.getSoldOut() == null) {
                    record.setSoldOut(true);
                }
            }
        }
        long total = result == null ? 0L : result.getTotal();
        vo.setList(records);
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setHasMore((long) pageNum * pageSize < total);
        return vo;
    }

    private User requireActiveUserForUpdate(Long userId) {
        User user = userMapper.lockById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在或已删除");
        }
        if (!Objects.equals(user.getStatus(), USER_STATUS_NORMAL)) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        return user;
    }
}
