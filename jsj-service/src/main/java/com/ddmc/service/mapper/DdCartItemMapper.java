package com.ddmc.service.mapper;


import com.ddmc.service.dto.cart.CartCountVo;
import com.ddmc.service.model.DdCartItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;


/**
 * 购物车明细表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdCartItemMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdCartItemMapper extends BaseMapper<DdCartItem> {

    /**
     * 查询用户全部未删除购物车明细（按加入时间倒序）
     */
    List<DdCartItem> selectByUserId(@Param("userId") Long userId);

    /**
     * 按用户与SKU加行锁查询购物车记录（包含已逻辑删除记录，用于合并数量或恢复原记录）
     */
    DdCartItem selectByUserAndSkuForUpdate(@Param("userId") Long userId, @Param("skuId") Long skuId);

    /**
     * 按明细ID与用户加行锁查询未删除购物车记录（校验数据归属）
     */
    DdCartItem selectByIdAndUserIdForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 按明细ID与用户查询未删除购物车记录（校验数据归属）
     */
    DdCartItem selectByIdAndUserId(@Param("id") Long id, @Param("userId") Long userId);

    /**
     * 新增合并或恢复逻辑删除记录：写入数量、勾选状态并置 is_delete = 0
     */
    int restoreOrUpdateCartItem(@Param("userId") Long userId, @Param("skuId") Long skuId,
                                @Param("quantity") Integer quantity, @Param("operatorId") Long operatorId,
                                @Param("now") Date now);

    /**
     * 更新未删除购物车明细数量（校验归属）
     */
    int updateQuantityByIdAndUser(@Param("id") Long id, @Param("userId") Long userId,
                                  @Param("quantity") Integer quantity, @Param("operatorId") Long operatorId,
                                  @Param("now") Date now);

    /**
     * 单项勾选/取消勾选（校验归属）
     */
    int updateCheckedByIdAndUser(@Param("id") Long id, @Param("userId") Long userId,
                                 @Param("checked") Integer checked, @Param("operatorId") Long operatorId,
                                 @Param("now") Date now);

    /**
     * 全选/取消全选
     */
    int updateCheckedAllByUser(@Param("userId") Long userId, @Param("checked") Integer checked,
                               @Param("operatorId") Long operatorId, @Param("now") Date now);

    /**
     * 批量逻辑删除（校验归属）
     */
    int logicDeleteByIds(@Param("userId") Long userId, @Param("ids") List<Long> ids,
                         @Param("operatorId") Long operatorId, @Param("now") Date now);

    /**
     * 统计用户购物车商品总数量与明细条数
     */
    CartCountVo selectCartCount(@Param("userId") Long userId);

}
