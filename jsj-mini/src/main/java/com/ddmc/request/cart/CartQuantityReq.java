package com.ddmc.request.cart;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 修改购物车商品数量入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CartQuantityReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 购物车明细ID */
    private Long cartItemId;

    /** 目标购买数量（正整数） */
    private Integer quantity;
}
