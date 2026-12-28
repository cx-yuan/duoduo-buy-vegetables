package com.ddmc.service.dto.cart;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 购物车列表与金额预估（金额由后端按最新SKU售价计算，单位：分）
 *
 * <p>有效已选商品与失效已选商品分开汇总：失效商品不参与有效结算金额。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "CartListVo", description = "购物车列表与金额预估")
public class CartListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "全部购物车明细（含失效商品，按最新业务数据计算）")
    private List<CartItemVo> items = new ArrayList<>();

    @JsonSerialize(contentUsing = ToStringSerializer.class)
    @ApiModelProperty(value = "有效且已勾选的购物车明细ID列表（为下一阶段订单结算保留的统一选中记录ID）")
    private List<Long> checkedValidItemIds = new ArrayList<>();

    @ApiModelProperty(value = "有效且已勾选商品总数量")
    private Integer validCheckedQuantity = 0;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "有效且已勾选商品预估金额（分，字符串传输避免精度丢失）")
    private Long validCheckedAmountCent = 0L;

    @ApiModelProperty(value = "失效且已勾选商品数量（不参与有效结算）")
    private Integer invalidCheckedCount = 0;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "失效且已勾选商品预估金额（分，仅供参考，不参与有效结算）")
    private Long invalidCheckedAmountCent = 0L;

    @ApiModelProperty(value = "是否全部勾选")
    private Boolean allChecked = false;

    @ApiModelProperty(value = "购物车全部商品总数量（用于数量角标）")
    private Integer totalQuantity = 0;

    @ApiModelProperty(value = "购物车明细条数")
    private Integer itemCount = 0;
}
