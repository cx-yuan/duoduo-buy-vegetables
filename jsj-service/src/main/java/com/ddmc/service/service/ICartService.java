package com.ddmc.service.service;

import com.ddmc.service.dto.cart.CartCountVo;
import com.ddmc.service.dto.cart.CartListVo;

import java.util.List;

/**
 * 消费者购物车服务（C07）
 *
 * <p>业务规则：</p>
 * <ul>
 *     <li>加入购物车由服务端重新校验商品可见性、SKU启用、库存已初始化且充足，不信任前端价格/库存/用户ID</li>
 *     <li>相同 SKU 合并数量，不同 SKU 独立展示；逻辑删除记录重新添加时恢复原记录并按本次数量初始化</li>
 *     <li>金额由后端按最新 SKU 售价计算（整数分），失效商品不参与有效结算金额</li>
 *     <li>所有详情、修改、删除、勾选操作均校验当前记录归属</li>
 *     <li>仅保存购买意向，不扣减/锁定库存、不生成库存流水</li>
 * </ul>
 *
 * <p>锁顺序约定：同一用户购物车写操作先锁 user 行，再按 SPU → SKU → 库存 顺序锁商品数据，
 * 最后操作购物车记录（user 行锁串行化同一用户的并发写操作）。</p>
 */
public interface ICartService {

    /**
     * 加入购物车（相同SKU合并数量），返回最新购物车数量统计
     */
    CartCountVo addItem(Long userId, Long skuId, Integer quantity);

    /**
     * 查询购物车列表与金额预估（含失效商品标识）
     */
    CartListVo getCart(Long userId);

    /**
     * 查询购物车数量统计（用于角标）
     */
    CartCountVo getCartCount(Long userId);

    /**
     * 修改购物车明细数量（正整数且不超过当前可售库存）
     */
    CartListVo updateQuantity(Long userId, Long cartItemId, Integer quantity);

    /**
     * 单项勾选/取消勾选（失效商品同样允许取消勾选）
     */
    CartListVo updateChecked(Long userId, Long cartItemId, Integer checked);

    /**
     * 全选/取消全选
     */
    CartListVo updateCheckedAll(Long userId, Integer checked);

    /**
     * 删除购物车明细（单项或批量，逻辑删除，校验归属）
     */
    CartListVo deleteItems(Long userId, List<Long> cartItemIds);
}
