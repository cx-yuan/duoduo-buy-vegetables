package com.ddmc.request.cart;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 单项勾选/取消勾选入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CartCheckReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 购物车明细ID */
    private Long cartItemId;

    /** 勾选状态：0否，1是 */
    private Integer checked;
}
