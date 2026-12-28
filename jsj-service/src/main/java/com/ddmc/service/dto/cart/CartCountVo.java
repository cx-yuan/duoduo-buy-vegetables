package com.ddmc.service.dto.cart;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 购物车数量统计（用于首页/商品详情购物车角标）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "CartCountVo", description = "购物车数量统计")
public class CartCountVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "购物车商品总数量")
    private Integer totalQuantity = 0;

    @ApiModelProperty(value = "购物车明细条数")
    private Integer itemCount = 0;
}
