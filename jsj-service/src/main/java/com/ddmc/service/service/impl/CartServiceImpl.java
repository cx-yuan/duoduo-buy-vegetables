package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.cart.CartCountVo;
import com.ddmc.service.dto.cart.CartItemVo;
import com.ddmc.service.dto.cart.CartListVo;
import com.ddmc.service.mapper.DdCartItemMapper;
import com.ddmc.service.mapper.DdProductSkuMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.mapper.DdProductStockMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.model.DdCartItem;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.model.User;
import com.ddmc.service.service.ICartService;
import com.ddmc.service.service.IDdProductImageService;
import com.ddmc.service.service.IDdProductSkuService;
import com.ddmc.service.service.IDdProductSkuSpecService;
import com.ddmc.service.service.IDdProductSpecService;
import com.ddmc.service.service.IDdProductSpecValueService;
import com.ddmc.service.service.IDdProductSpuService;
import com.ddmc.service.service.IDdProductStockService;
import com.ddmc.service.support.MallCatalogSupport;
import com.ddmc.service.support.MoneySupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 消费者购物车服务实现（jsj-service）
 */
@Service
@Slf4j
public class CartServiceImpl implements ICartService {

    /** 用户状态：正常 */
    private static final int USER_STATUS_NORMAL = 1;
    /** 商品上下架状态：已上架 */
    private static final int PUBLISH_STATUS_ONLINE = 1;
    /** SKU状态：启用 */
    private static final int SKU_STATUS_ENABLED = 1;
    /** 图片类型：展示图 */
    private static final int IMAGE_TYPE_DISPLAY = 1;
    /** 默认规格组合文本 */
    private static final String DEFAULT_SPEC_TEXT = "默认";
    /** 单个SKU最大购买数量 */
    private static final int MAX_QUANTITY = 999;
    /** 批量删除上限 */
    private static final int MAX_BATCH_DELETE = 100;
    /** 库存不足失效原因前缀（该状态商品仍可售，可通过调低数量恢复） */
    private static final String INVALID_REASON_STOCK_SHORT_PREFIX = "库存不足（仅剩";

    @Resource
    private UserMapper userMapper;
    @Resource
    private DdCartItemMapper cartItemMapper;
    @Resource
    private DdProductSpuMapper ddProductSpuMapper;
    @Resource
    private DdProductSkuMapper ddProductSkuMapper;
    @Resource
    private DdProductStockMapper ddProductStockMapper;
    @Resource
    private MallCatalogSupport mallCatalogSupport;
    @Resource
    private IDdProductSpuService ddProductSpuService;
    @Resource
    private IDdProductSkuService ddProductSkuService;
    @Resource
    private IDdProductStockService ddProductStockService;
    @Resource
    private IDdProductSpecService ddProductSpecService;
    @Resource
    private IDdProductSpecValueService ddProductSpecValueService;
    @Resource
    private IDdProductSkuSpecService ddProductSkuSpecService;
    @Resource
    private IDdProductImageService ddProductImageService;

    // ==================== 写操作 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartCountVo addItem(Long userId, Long skuId, Integer quantity) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (skuId == null) {
            throw new BusinessException("请选择商品规格");
        }
        int addQuantity = normalizeQuantity(quantity, "购买数量");
        requireActiveUserForUpdate(userId);

        // 先读取SKU所属商品，再按 SPU → SKU → 库存 顺序加锁并校验（与库存/商品编辑锁顺序一致）
        DdProductSku skuRef = ddProductSkuService.getById(skuId);
        if (skuRef == null) {
            throw new BusinessException("商品规格不存在或已下架");
        }
        Long spuId = skuRef.getSpuId();
        DdProductSpu spu = spuId == null ? null : ddProductSpuMapper.lockById(spuId);
        DdProductSku sku = ddProductSkuMapper.lockById(skuId);
        DdProductStock stock = ddProductStockMapper.lockBySkuId(skuId);
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        requirePurchasable(spu, sku, stock, spuId, addQuantity, validCategories);

        DdCartItem existing = cartItemMapper.selectByUserAndSkuForUpdate(userId, skuId);
        Date now = new Date();
        if (existing == null) {
            // 新增记录：最终数量即本次添加数量，统一校验上限与真实库存
            validateFinalQuantity(stock, addQuantity);
            DdCartItem entity = new DdCartItem();
            entity.setUserId(userId);
            entity.setSkuId(skuId);
            entity.setQuantity(addQuantity);
            entity.setIsChecked(1);
            entity.setIsDelete(0);
            entity.setCreateBy(userId);
            entity.setUpdateBy(userId);
            entity.setCreateTime(now);
            entity.setUpdateTime(now);
            try {
                int rows = cartItemMapper.insert(entity);
                if (rows <= 0 || entity.getId() == null) {
                    throw new BusinessException("加入购物车失败，请重试");
                }
            } catch (DuplicateKeyException e) {
                // 并发兜底：唯一索引冲突时恢复/合并已有记录
                log.warn("并发加入购物车触发唯一约束冲突, userId={}, skuId={}", userId, skuId, e);
                DdCartItem concurrent = cartItemMapper.selectByUserAndSkuForUpdate(userId, skuId);
                if (concurrent == null) {
                    throw new BusinessException("加入购物车失败，请重试");
                }
                int targetQuantity = resolveFinalQuantity(concurrent, addQuantity, stock);
                int rows = cartItemMapper.restoreOrUpdateCartItem(userId, skuId, targetQuantity, userId, now);
                if (rows <= 0) {
                    throw new BusinessException("加入购物车失败，请重试");
                }
            }
        } else {
            // 已逻辑删除记录：恢复原记录并按本次添加数量重新初始化；未删除记录：合并数量
            // 无论合并还是恢复，最终数量均统一校验上限与真实库存
            int targetQuantity = resolveFinalQuantity(existing, addQuantity, stock);
            int rows = cartItemMapper.restoreOrUpdateCartItem(userId, skuId, targetQuantity, userId, now);
            if (rows <= 0) {
                throw new BusinessException("加入购物车失败，请重试");
            }
        }
        return getCartCount(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartListVo updateQuantity(Long userId, Long cartItemId, Integer quantity) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (cartItemId == null) {
            throw new BusinessException("购物车商品ID不能为空");
        }
        int targetQuantity = normalizeQuantity(quantity, "购买数量");
        requireActiveUserForUpdate(userId);

        DdCartItem item = cartItemMapper.selectByIdAndUserIdForUpdate(cartItemId, userId);
        if (item == null) {
            throw new BusinessException("购物车商品不存在");
        }
        DdProductSku skuRef = ddProductSkuService.getById(item.getSkuId());
        if (skuRef == null) {
            throw new BusinessException("商品规格已失效，请删除该商品");
        }
        Long spuId = skuRef.getSpuId();
        DdProductSpu spu = spuId == null ? null : ddProductSpuMapper.lockById(spuId);
        DdProductSku sku = ddProductSkuMapper.lockById(item.getSkuId());
        DdProductStock stock = ddProductStockMapper.lockBySkuId(item.getSkuId());
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        requirePurchasable(spu, sku, stock, spuId, targetQuantity, validCategories);

        int rows = cartItemMapper.updateQuantityByIdAndUser(item.getId(), userId, targetQuantity, userId, new Date());
        if (rows <= 0) {
            throw new BusinessException("更新购物车数量失败，请重试");
        }
        return getCart(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartListVo updateChecked(Long userId, Long cartItemId, Integer checked) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (cartItemId == null) {
            throw new BusinessException("购物车商品ID不能为空");
        }
        int checkedValue = normalizeChecked(checked);
        requireActiveUserForUpdate(userId);

        DdCartItem item = cartItemMapper.selectByIdAndUserIdForUpdate(cartItemId, userId);
        if (item == null) {
            throw new BusinessException("购物车商品不存在");
        }
        if (Objects.equals(item.getIsChecked(), checkedValue)) {
            return getCart(userId);
        }
        int rows = cartItemMapper.updateCheckedByIdAndUser(item.getId(), userId, checkedValue, userId, new Date());
        if (rows <= 0) {
            throw new BusinessException("更新勾选状态失败，请重试");
        }
        return getCart(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartListVo updateCheckedAll(Long userId, Integer checked) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        int checkedValue = normalizeChecked(checked);
        requireActiveUserForUpdate(userId);
        int rows = cartItemMapper.updateCheckedAllByUser(userId, checkedValue, userId, new Date());
        if (rows <= 0) {
            CartCountVo count = cartItemMapper.selectCartCount(userId);
            if (count != null && count.getItemCount() != null && count.getItemCount() > 0) {
                throw new BusinessException("更新勾选状态失败，请重试");
            }
        }
        return getCart(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CartListVo deleteItems(Long userId, List<Long> cartItemIds) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (cartItemIds == null || cartItemIds.isEmpty()) {
            throw new BusinessException("请选择要删除的购物车商品");
        }
        List<Long> ids = new ArrayList<>();
        for (Long id : cartItemIds) {
            if (id != null && !ids.contains(id)) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            throw new BusinessException("请选择要删除的购物车商品");
        }
        if (ids.size() > MAX_BATCH_DELETE) {
            throw new BusinessException("单次最多删除" + MAX_BATCH_DELETE + "条购物车商品");
        }
        requireActiveUserForUpdate(userId);
        // 幂等删除：仅删除属于当前用户的未删除记录，不存在或已删除均视为成功
        cartItemMapper.logicDeleteByIds(userId, ids, userId, new Date());
        return getCart(userId);
    }

    // ==================== 读操作 ====================

    @Override
    public CartCountVo getCartCount(Long userId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        CartCountVo count = cartItemMapper.selectCartCount(userId);
        if (count == null) {
            count = new CartCountVo();
        }
        if (count.getTotalQuantity() == null) {
            count.setTotalQuantity(0);
        }
        if (count.getItemCount() == null) {
            count.setItemCount(0);
        }
        return count;
    }

    @Override
    public CartListVo getCart(Long userId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        CartListVo vo = new CartListVo();
        List<DdCartItem> items = cartItemMapper.selectByUserId(userId);
        if (items == null || items.isEmpty()) {
            return vo;
        }

        // 批量加载SKU、SPU、库存、规格、图片，避免 N+1 查询
        List<Long> skuIds = new ArrayList<>();
        for (DdCartItem item : items) {
            if (item.getSkuId() != null && !skuIds.contains(item.getSkuId())) {
                skuIds.add(item.getSkuId());
            }
        }
        Map<Long, DdProductSku> skuMap = new HashMap<>();
        if (!skuIds.isEmpty()) {
            List<DdProductSku> skus = ddProductSkuService.list(Wrappers.<DdProductSku>lambdaQuery()
                    .in(DdProductSku::getId, skuIds));
            if (skus != null) {
                for (DdProductSku sku : skus) {
                    skuMap.put(sku.getId(), sku);
                }
            }
        }
        List<Long> spuIds = new ArrayList<>();
        for (DdProductSku sku : skuMap.values()) {
            if (sku.getSpuId() != null && !spuIds.contains(sku.getSpuId())) {
                spuIds.add(sku.getSpuId());
            }
        }
        Map<Long, DdProductSpu> spuMap = new HashMap<>();
        if (!spuIds.isEmpty()) {
            List<DdProductSpu> spus = ddProductSpuService.list(Wrappers.<DdProductSpu>lambdaQuery()
                    .in(DdProductSpu::getId, spuIds));
            if (spus != null) {
                for (DdProductSpu spu : spus) {
                    spuMap.put(spu.getId(), spu);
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
        Map<Long, DdProductCategory> validCategories = mallCatalogSupport.loadValidCategories();
        Map<Long, String> specTextMap = buildSpecTextMap(skuIds, skuMap);
        Map<Long, String> skuImageMap = new HashMap<>();
        Map<Long, String> spuCoverMap = new HashMap<>();
        loadImageMaps(spuIds, skuImageMap, spuCoverMap);

        int validCheckedQuantity = 0;
        long validCheckedAmount = 0L;
        int invalidCheckedCount = 0;
        long invalidCheckedAmount = 0L;
        int totalQuantity = 0;
        boolean allChecked = true;
        List<Long> checkedValidItemIds = new ArrayList<>();

        for (DdCartItem item : items) {
            CartItemVo itemVo = new CartItemVo();
            itemVo.setCartItemId(item.getId());
            itemVo.setSkuId(item.getSkuId());
            int itemQuantity = safeQuantity(item.getQuantity());
            itemVo.setQuantity(itemQuantity);
            boolean checked = Objects.equals(item.getIsChecked(), 1);
            itemVo.setChecked(checked);

            DdProductSku sku = item.getSkuId() == null ? null : skuMap.get(item.getSkuId());
            DdProductSpu spu = null;
            if (sku != null) {
                itemVo.setSpuId(sku.getSpuId());
                spu = sku.getSpuId() == null ? null : spuMap.get(sku.getSpuId());
                itemVo.setSkuName(sku.getSkuName());
                itemVo.setUnitName(sku.getUnitName());
                itemVo.setSalePriceCent(sku.getSalePriceCent());
                itemVo.setSpecText(specTextMap.getOrDefault(sku.getId(), DEFAULT_SPEC_TEXT));
                String skuImage = skuImageMap.get(sku.getId());
                String spuCover = spu == null ? null : spuCoverMap.get(spu.getId());
                itemVo.setCoverImage(skuImage != null ? skuImage : spuCover);
            } else {
                itemVo.setSpecText(DEFAULT_SPEC_TEXT);
            }
            if (spu != null) {
                itemVo.setSpuName(spu.getSpuName());
            } else {
                itemVo.setSpuName("商品已失效");
            }
            DdProductStock stock = item.getSkuId() == null ? null : stockMap.get(item.getSkuId());
            boolean stockInitialized = stock != null && stock.getStockQuantity() != null;
            if (stockInitialized) {
                itemVo.setStockQuantity(stock.getStockQuantity());
            }

            String invalidReason = resolveInvalidReason(sku, spu, stock, itemQuantity, validCategories);
            Long price = itemVo.getSalePriceCent();
            // 历史异常价格/金额不能导致整个购物车无法加载：仅标记该商品异常并禁止结算
            boolean priceAbnormal = false;
            Long subtotal = null;
            if (price == null) {
                if (sku != null) {
                    priceAbnormal = true;
                }
            } else if (MoneySupport.isPriceAbnormal(price)) {
                priceAbnormal = true;
            } else {
                try {
                    subtotal = MoneySupport.multiply(price, itemQuantity);
                } catch (BusinessException e) {
                    priceAbnormal = true;
                }
            }
            if (priceAbnormal && invalidReason == null) {
                invalidReason = "商品价格异常";
            }
            if (priceAbnormal) {
                // 异常价格不展示也不参与任何金额计算
                itemVo.setSalePriceCent(null);
            }
            boolean valid = invalidReason == null;
            boolean stockInsufficient = invalidReason != null
                    && invalidReason.startsWith(INVALID_REASON_STOCK_SHORT_PREFIX);
            itemVo.setValid(valid);
            itemVo.setStockInsufficient(stockInsufficient);
            itemVo.setInvalidReason(invalidReason);
            itemVo.setSubtotalCent(priceAbnormal ? null : subtotal);
            long subtotalValue = (priceAbnormal || subtotal == null) ? 0L : subtotal;

            totalQuantity += itemQuantity;
            if (!checked) {
                allChecked = false;
            }
            if (valid && checked) {
                validCheckedQuantity += itemQuantity;
                validCheckedAmount = MoneySupport.add(validCheckedAmount, subtotalValue);
                if (item.getId() != null) {
                    checkedValidItemIds.add(item.getId());
                }
            } else if (!valid && checked) {
                invalidCheckedCount++;
                invalidCheckedAmount = MoneySupport.add(invalidCheckedAmount, subtotalValue);
            }
            vo.getItems().add(itemVo);
        }

        vo.setCheckedValidItemIds(checkedValidItemIds);
        vo.setValidCheckedQuantity(validCheckedQuantity);
        vo.setValidCheckedAmountCent(validCheckedAmount);
        vo.setInvalidCheckedCount(invalidCheckedCount);
        vo.setInvalidCheckedAmountCent(invalidCheckedAmount);
        vo.setAllChecked(allChecked && !items.isEmpty());
        vo.setTotalQuantity(totalQuantity);
        vo.setItemCount(items.size());
        return vo;
    }

    // ==================== 内部方法 ====================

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

    /**
     * 校验商品/SKU/库存可售性（已按 SPU → SKU → 库存 加锁）
     */
    private void requirePurchasable(DdProductSpu spu, DdProductSku sku, DdProductStock stock, Long expectedSpuId,
                                    long quantity, Map<Long, DdProductCategory> validCategories) {
        if (spu == null || !Objects.equals(spu.getPublishStatus(), PUBLISH_STATUS_ONLINE)) {
            throw new BusinessException("商品已下架或不存在");
        }
        if (spu.getCategoryId() == null || !mallCatalogSupport.isCategoryVisible(spu.getCategoryId(), validCategories)) {
            throw new BusinessException("商品所属分类已停用，暂不可购买");
        }
        if (sku == null || !Objects.equals(sku.getSpuId(), expectedSpuId)) {
            throw new BusinessException("商品规格不存在或已失效");
        }
        if (!Objects.equals(sku.getStatus(), SKU_STATUS_ENABLED)) {
            throw new BusinessException("商品规格已停用");
        }
        // 异常售价统一复用 MoneySupport 校验：空价格/负数/超过业务上限均不可加入购物车或修改购买数量
        if (sku.getSalePriceCent() == null || MoneySupport.isPriceAbnormal(sku.getSalePriceCent())) {
            throw new BusinessException("商品价格异常，暂不可购买");
        }
        if (stock == null || stock.getStockQuantity() == null) {
            throw new BusinessException("商品库存未初始化，暂不可购买");
        }
        if (stock.getStockQuantity() <= 0) {
            throw new BusinessException("商品已售罄");
        }
        validateFinalQuantity(stock, quantity);
    }

    /**
     * 计算购物车最终数量并统一校验上限与真实库存：
     * 逻辑删除记录恢复时按本次添加数量重新初始化，未删除记录合并数量；
     * 使用 long 计算避免数量相加时发生整数溢出。
     */
    private int resolveFinalQuantity(DdCartItem existing, int addQuantity, DdProductStock stock) {
        long targetQuantity = isDeleted(existing)
                ? addQuantity
                : (long) safeQuantity(existing.getQuantity()) + addQuantity;
        validateFinalQuantity(stock, targetQuantity);
        return (int) targetQuantity;
    }

    /**
     * 统一校验购物车最终数量（新增、合并、恢复、更新数量共用）：不超过上限且不超过真实可售库存
     */
    private void validateFinalQuantity(DdProductStock stock, long targetQuantity) {
        if (targetQuantity <= 0) {
            throw new BusinessException("购买数量必须为正整数");
        }
        if (targetQuantity > MAX_QUANTITY) {
            throw new BusinessException("购买数量不能超过" + MAX_QUANTITY);
        }
        requireStockSufficient(stock, targetQuantity);
    }

    private void requireStockSufficient(DdProductStock stock, long requiredQuantity) {
        if (stock == null || stock.getStockQuantity() == null) {
            throw new BusinessException("商品库存未初始化，暂不可购买");
        }
        if (stock.getStockQuantity() <= 0) {
            throw new BusinessException("商品已售罄");
        }
        if (requiredQuantity > stock.getStockQuantity()) {
            throw new BusinessException("商品库存不足，当前可售库存为" + stock.getStockQuantity());
        }
    }

    /**
     * 金额计算（分）：统一委托 MoneySupport，保留精确乘法/加法及溢出校验
     */
    private long safeMultiply(Long price, int quantity) {
        return MoneySupport.multiply(price, quantity);
    }

    /**
     * 金额合计（分）：统一委托 MoneySupport，保留精确加法及溢出校验
     */
    private long safeAdd(long amount, long delta) {
        return MoneySupport.add(amount, delta);
    }

    /**
     * 计算购物车商品失效原因，返回 null 表示有效可结算
     */
    private String resolveInvalidReason(DdProductSku sku, DdProductSpu spu, DdProductStock stock, int quantity,
                                        Map<Long, DdProductCategory> validCategories) {
        if (sku == null) {
            return "商品规格已失效";
        }
        if (spu == null) {
            return "商品已下架或已删除";
        }
        if (!Objects.equals(spu.getPublishStatus(), PUBLISH_STATUS_ONLINE)) {
            return "商品已下架";
        }
        if (spu.getCategoryId() == null || !mallCatalogSupport.isCategoryVisible(spu.getCategoryId(), validCategories)) {
            return "商品所属分类已停用";
        }
        if (!Objects.equals(sku.getStatus(), SKU_STATUS_ENABLED)) {
            return "商品规格已停用";
        }
        if (stock == null || stock.getStockQuantity() == null) {
            return "库存未初始化";
        }
        if (stock.getStockQuantity() <= 0) {
            return "商品已售罄";
        }
        if (quantity > stock.getStockQuantity()) {
            return INVALID_REASON_STOCK_SHORT_PREFIX + stock.getStockQuantity() + "件）";
        }
        return null;
    }

    /**
     * 批量构建 SKU 规格组合文本
     */
    private Map<Long, String> buildSpecTextMap(List<Long> skuIds, Map<Long, DdProductSku> skuMap) {
        Map<Long, String> result = new HashMap<>();
        if (skuIds.isEmpty()) {
            return result;
        }
        List<DdProductSkuSpec> relations = ddProductSkuSpecService.list(Wrappers.<DdProductSkuSpec>lambdaQuery()
                .in(DdProductSkuSpec::getSkuId, skuIds));
        if (relations == null || relations.isEmpty()) {
            return result;
        }
        List<Long> specIds = new ArrayList<>();
        List<Long> valueIds = new ArrayList<>();
        Map<Long, Map<Long, Long>> skuSpecValueMap = new HashMap<>();
        for (DdProductSkuSpec relation : relations) {
            if (relation.getSpecId() != null && !specIds.contains(relation.getSpecId())) {
                specIds.add(relation.getSpecId());
            }
            if (relation.getSpecValueId() != null && !valueIds.contains(relation.getSpecValueId())) {
                valueIds.add(relation.getSpecValueId());
            }
            skuSpecValueMap.computeIfAbsent(relation.getSkuId(), key -> new HashMap<>())
                    .put(relation.getSpecId(), relation.getSpecValueId());
        }
        Map<Long, DdProductSpecValue> valueMap = new HashMap<>();
        if (!valueIds.isEmpty()) {
            List<DdProductSpecValue> values = ddProductSpecValueService.list(Wrappers.<DdProductSpecValue>lambdaQuery()
                    .in(DdProductSpecValue::getId, valueIds));
            if (values != null) {
                for (DdProductSpecValue value : values) {
                    valueMap.put(value.getId(), value);
                }
            }
        }
        // 按 SPU 分组规格并保持排序
        List<Long> spuIds = new ArrayList<>();
        for (DdProductSku sku : skuMap.values()) {
            if (sku.getSpuId() != null && !spuIds.contains(sku.getSpuId())) {
                spuIds.add(sku.getSpuId());
            }
        }
        Map<Long, List<DdProductSpec>> specsBySpu = new HashMap<>();
        if (!spuIds.isEmpty()) {
            List<DdProductSpec> specs = ddProductSpecService.list(Wrappers.<DdProductSpec>lambdaQuery()
                    .in(DdProductSpec::getSpuId, spuIds)
                    .orderByAsc(DdProductSpec::getSortOrder)
                    .orderByAsc(DdProductSpec::getId));
            if (specs != null) {
                for (DdProductSpec spec : specs) {
                    specsBySpu.computeIfAbsent(spec.getSpuId(), key -> new ArrayList<>()).add(spec);
                }
            }
        }
        for (Long skuId : skuIds) {
            DdProductSku sku = skuMap.get(skuId);
            if (sku == null) {
                continue;
            }
            Map<Long, Long> specValueMap = skuSpecValueMap.getOrDefault(skuId, Collections.emptyMap());
            List<String> names = new ArrayList<>();
            for (DdProductSpec spec : specsBySpu.getOrDefault(sku.getSpuId(), Collections.emptyList())) {
                Long valueId = specValueMap.get(spec.getId());
                if (valueId == null) {
                    continue;
                }
                DdProductSpecValue value = valueMap.get(valueId);
                if (value != null && value.getValueName() != null) {
                    names.add(value.getValueName());
                }
            }
            result.put(skuId, names.isEmpty() ? DEFAULT_SPEC_TEXT : String.join(" / ", names));
        }
        return result;
    }

    /**
     * 批量加载 SKU 专属图与 SPU 封面图（仅展示图 image_type=1）
     */
    private void loadImageMaps(List<Long> spuIds, Map<Long, String> skuImageMap, Map<Long, String> spuCoverMap) {
        if (spuIds.isEmpty()) {
            return;
        }
        List<DdProductImage> images = ddProductImageService.list(Wrappers.<DdProductImage>lambdaQuery()
                .in(DdProductImage::getSpuId, spuIds)
                .eq(DdProductImage::getImageType, IMAGE_TYPE_DISPLAY)
                .orderByAsc(DdProductImage::getSortOrder)
                .orderByAsc(DdProductImage::getId));
        if (images == null) {
            return;
        }
        for (DdProductImage image : images) {
            if (image.getImageUrl() == null || image.getImageUrl().trim().isEmpty()) {
                continue;
            }
            if (image.getSkuId() != null) {
                skuImageMap.putIfAbsent(image.getSkuId(), image.getImageUrl());
            } else if (image.getSpuId() != null) {
                spuCoverMap.putIfAbsent(image.getSpuId(), image.getImageUrl());
            }
        }
    }

    private boolean isDeleted(DdCartItem item) {
        return item != null && Objects.equals(item.getIsDelete(), 1);
    }

    private int safeQuantity(Integer quantity) {
        return quantity == null || quantity < 0 ? 0 : quantity;
    }

    private int normalizeQuantity(Integer quantity, String label) {
        if (quantity == null || quantity <= 0) {
            throw new BusinessException(label + "必须为正整数");
        }
        if (quantity > MAX_QUANTITY) {
            throw new BusinessException(label + "不能超过" + MAX_QUANTITY);
        }
        return quantity;
    }

    private int normalizeChecked(Integer checked) {
        if (checked == null || (checked != 0 && checked != 1)) {
            throw new BusinessException("勾选状态不合法");
        }
        return checked;
    }
}
