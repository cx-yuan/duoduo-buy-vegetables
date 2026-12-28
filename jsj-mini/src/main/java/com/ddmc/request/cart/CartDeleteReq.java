package com.ddmc.request.cart;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 批量删除购物车商品入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CartDeleteReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 购物车明细ID列表 */
    private List<Long> cartItemIds;
}
