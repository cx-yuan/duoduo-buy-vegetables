package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.cart.CartAddReq;
import com.ddmc.request.cart.CartCheckAllReq;
import com.ddmc.request.cart.CartCheckReq;
import com.ddmc.request.cart.CartDeleteReq;
import com.ddmc.request.cart.CartQuantityReq;
import com.ddmc.service.dto.cart.CartCountVo;
import com.ddmc.service.dto.cart.CartListVo;
import com.ddmc.service.service.ICartService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;

/**
 * 消费者购物车（C07）
 *
 * <p>默认鉴权拦截（需登录），用户身份统一从服务端 UserContext 获取；
 * 价格、库存、可售状态均由服务端按最新业务数据重新校验与计算，不信任前端传入。</p>
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    @Resource
    private ICartService cartService;

    /**
     * 购物车列表与金额预估（含失效商品标识）
     */
    @GetMapping("/list")
    public Result<CartListVo> list() {
        return Result.ok(cartService.getCart(requireUserId()));
    }

    /**
     * 购物车数量统计（用于角标）
     */
    @GetMapping("/count")
    public Result<CartCountVo> count() {
        return Result.ok(cartService.getCartCount(requireUserId()));
    }

    /**
     * 加入购物车（相同SKU合并数量）
     */
    @PostMapping("/add")
    public Result<CartCountVo> add(@RequestBody CartAddReq req) {
        Long userId = requireUserId();
        if (req == null || req.getSkuId() == null) {
            throw new ServiceException("请选择商品规格");
        }
        return Result.ok(cartService.addItem(userId, req.getSkuId(), req.getQuantity()));
    }

    /**
     * 修改购物车商品数量
     */
    @PutMapping("/quantity")
    public Result<CartListVo> updateQuantity(@RequestBody CartQuantityReq req) {
        Long userId = requireUserId();
        if (req == null || req.getCartItemId() == null) {
            throw new ServiceException("购物车商品ID不能为空");
        }
        return Result.ok(cartService.updateQuantity(userId, req.getCartItemId(), req.getQuantity()));
    }

    /**
     * 单项勾选/取消勾选
     */
    @PutMapping("/check")
    public Result<CartListVo> check(@RequestBody CartCheckReq req) {
        Long userId = requireUserId();
        if (req == null || req.getCartItemId() == null) {
            throw new ServiceException("购物车商品ID不能为空");
        }
        return Result.ok(cartService.updateChecked(userId, req.getCartItemId(), req.getChecked()));
    }

    /**
     * 全选/取消全选
     */
    @PutMapping("/check-all")
    public Result<CartListVo> checkAll(@RequestBody CartCheckAllReq req) {
        Long userId = requireUserId();
        if (req == null) {
            throw new ServiceException("勾选状态不能为空");
        }
        return Result.ok(cartService.updateCheckedAll(userId, req.getChecked()));
    }

    /**
     * 删除单项购物车商品（逻辑删除，幂等）
     */
    @DeleteMapping("/{cartItemId}")
    public Result<CartListVo> delete(@PathVariable("cartItemId") Long cartItemId) {
        return Result.ok(cartService.deleteItems(requireUserId(), Collections.singletonList(cartItemId)));
    }

    /**
     * 批量删除购物车商品（逻辑删除，幂等）
     */
    @PostMapping("/delete")
    public Result<CartListVo> deleteBatch(@RequestBody CartDeleteReq req) {
        Long userId = requireUserId();
        if (req == null || req.getCartItemIds() == null || req.getCartItemIds().isEmpty()) {
            throw new ServiceException("请选择要删除的购物车商品");
        }
        return Result.ok(cartService.deleteItems(userId, req.getCartItemIds()));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
