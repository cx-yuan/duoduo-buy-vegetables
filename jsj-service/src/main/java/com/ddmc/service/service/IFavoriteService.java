package com.ddmc.service.service;

import com.ddmc.service.dto.favorite.FavoritePageVo;

/**
 * 消费者商品收藏服务（C06）
 *
 * <p>业务规则：</p>
 * <ul>
 *     <li>收藏以 SPU 为单位，用户ID由服务端传入，不接受前端指定</li>
 *     <li>相同用户不能重复收藏同一商品；重复收藏、重复取消均幂等</li>
 *     <li>取消收藏采用逻辑删除，重新收藏时恢复原记录（避免 user_id + spu_id 唯一索引冲突）</li>
 *     <li>不允许收藏已下架、已删除或不可见商品</li>
 *     <li>收藏后商品失效时保留收藏记录并标记不可用，允许取消收藏</li>
 * </ul>
 */
public interface IFavoriteService {

    /**
     * 收藏商品（幂等）；商品必须可见可售
     */
    boolean addFavorite(Long userId, Long spuId);

    /**
     * 取消收藏（幂等，逻辑删除）
     */
    boolean cancelFavorite(Long userId, Long spuId);

    /**
     * 查询当前用户是否已收藏指定商品
     */
    boolean isFavorited(Long userId, Long spuId);

    /**
     * 我的收藏分页列表（含已失效商品，实时计算价格与可售状态）
     */
    FavoritePageVo selectMyFavorites(Long userId, Integer pageNum, Integer pageSize);
}
