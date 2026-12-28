package com.ddmc.service.support;

import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.mapper.DdProductSkuMapper;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.mapper.DdProductStockMapper;
import com.ddmc.service.model.DdOrderItem;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 订单库存返还统一加锁支持（取消订单/售后退款等库存返还场景复用）
 *
 * <p>统一锁顺序：SPU（ID升序）→ SKU（ID升序）→ 库存记录（ID升序），
 * 避免与下单、库存管理、商品编辑等操作形成反向锁顺序导致死锁。</p>
 */
@Component
public class StockReturnLockSupport {

    @Resource
    private DdProductSpuMapper ddProductSpuMapper;
    @Resource
    private DdProductSkuMapper ddProductSkuMapper;
    @Resource
    private DdProductStockMapper ddProductStockMapper;

    /**
     * 按 SPU(升序) -> SKU(升序) -> 库存(升序) 锁定订单明细涉及的库存相关行
     */
    public void lockProductRowsForReturn(List<DdOrderItem> items) {
        if (items == null || items.isEmpty()) {
            return;
        }
        Set<Long> spuIds = new TreeSet<>();
        Set<Long> skuIds = new TreeSet<>();
        for (DdOrderItem item : items) {
            if (item.getSkuId() == null) {
                continue;
            }
            skuIds.add(item.getSkuId());
            if (item.getSpuId() != null) {
                spuIds.add(item.getSpuId());
            }
        }
        for (Long spuId : spuIds) {
            if (ddProductSpuMapper.lockById(spuId) == null) {
                throw new BusinessException("商品不存在或已删除，无法返还库存，请联系管理员");
            }
        }
        for (Long skuId : skuIds) {
            if (ddProductSkuMapper.lockById(skuId) == null) {
                throw new BusinessException("商品规格不存在或已删除，无法返还库存，请联系管理员");
            }
        }
        for (Long skuId : skuIds) {
            if (ddProductStockMapper.lockBySkuId(skuId) == null) {
                throw new BusinessException("商品库存记录不存在，无法返还库存，请联系管理员");
            }
        }
    }

    /**
     * 按 SPU ID 升序、SKU ID 升序排列订单明细，保证库存返还与流水写入顺序稳定
     */
    public List<DdOrderItem> sortItemsForReturn(List<DdOrderItem> items) {
        if (items == null) {
            return new java.util.ArrayList<>();
        }
        List<DdOrderItem> sorted = new java.util.ArrayList<>(items);
        sorted.sort(Comparator
                .comparing((DdOrderItem item) -> item.getSpuId() == null ? 0L : item.getSpuId())
                .thenComparing(item -> item.getSkuId() == null ? 0L : item.getSkuId()));
        return sorted;
    }
}
