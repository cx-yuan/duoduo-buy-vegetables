package com.ddmc.request.cart;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 全选/取消全选入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class CartCheckAllReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 勾选状态：0否，1是 */
    private Integer checked;
}
