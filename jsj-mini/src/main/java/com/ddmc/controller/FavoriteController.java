package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.favorite.FavoriteSpuReq;
import com.ddmc.service.dto.favorite.FavoritePageVo;
import com.ddmc.service.service.IFavoriteService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消费者商品收藏（C06）
 *
 * <p>默认鉴权拦截（需登录），用户身份统一从服务端 UserContext 获取，不接受前端传入 userId；
 * 收藏以 SPU 为单位，重复收藏/取消幂等。</p>
 */
@RestController
@RequestMapping("/api/favorite")
public class FavoriteController {

    @Resource
    private IFavoriteService favoriteService;

    /**
     * 查询当前用户是否已收藏指定商品
     */
    @GetMapping("/check")
    public Result<Boolean> check(@RequestParam("spuId") Long spuId) {
        return Result.ok(favoriteService.isFavorited(requireUserId(), spuId));
    }

    /**
     * 我的收藏分页列表
     */
    @GetMapping("/list")
    public Result<FavoritePageVo> list(@RequestParam(value = "pageNum", required = false) Integer pageNum,
                                       @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        return Result.ok(favoriteService.selectMyFavorites(requireUserId(), pageNum, pageSize));
    }

    /**
     * 收藏商品（幂等）
     */
    @PostMapping
    public Result<Boolean> add(@RequestBody FavoriteSpuReq req) {
        Long userId = requireUserId();
        if (req == null || req.getSpuId() == null) {
            throw new ServiceException("商品ID不能为空");
        }
        return Result.ok(favoriteService.addFavorite(userId, req.getSpuId()));
    }

    /**
     * 取消收藏（幂等）
     */
    @DeleteMapping("/{spuId}")
    public Result<Boolean> cancel(@PathVariable("spuId") Long spuId) {
        return Result.ok(favoriteService.cancelFavorite(requireUserId(), spuId));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
