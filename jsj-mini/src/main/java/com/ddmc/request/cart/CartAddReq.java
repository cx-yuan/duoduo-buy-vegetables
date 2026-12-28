package com.ddmc.request.cart;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 加入购物车入参（价格、库存、用户ID等均由服务端重新校验/计算，不接受前端传入）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CartAddReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 商品SKU ID */
    private Long skuId;

    /** 购买数量（正整数） */
    private Integer quantity;
}
