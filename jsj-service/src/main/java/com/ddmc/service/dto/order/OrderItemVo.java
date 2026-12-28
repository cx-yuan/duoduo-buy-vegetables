package com.ddmc.service.dto.order;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 订单商品快照（列表与详情共用，全部来自订单明细快照表，不随商品/自提点后续变更而改变）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderItemVo", description = "订单商品快照")
public class OrderItemVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单明细ID")
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID")
    private Long spuId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "商品名称快照")
    private String spuName;

    @ApiModelProperty(value = "SKU名称快照")
    private String skuName;

    @ApiModelProperty(value = "规格组合文本快照")
    private String specText;

    @ApiModelProperty(value = "销售单位快照")
    private String unitName;

    @ApiModelProperty(value = "商品图片快照")
    private String imageUrl;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "成交单价（分，字符串传输）")
    private Long unitPriceCent;

    @ApiModelProperty(value = "购买数量")
    private Integer quantity;

    @ApiModelProperty(value = "是否已评价（订单详情/评价接口返回）")
    private Boolean reviewed;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "评价ID（已评价时返回）")
    private Long reviewId;

    @ApiModelProperty(value = "评价展示状态：0隐藏 1显示（已评价时返回）")
    private Integer reviewStatus;

    @ApiModelProperty(value = "评价评分：1-5（已评价时返回）")
    private Integer reviewScore;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "明细金额（分，字符串传输）")
    private Long amountCent;
}
