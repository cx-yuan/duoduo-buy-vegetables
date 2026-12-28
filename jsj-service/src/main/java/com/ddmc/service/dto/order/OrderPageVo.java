package com.ddmc.service.dto.order;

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
 * 消费者端订单分页结果
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderPageVo", description = "我的订单分页结果")
public class OrderPageVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "当前页订单列表")
    private List<OrderListItemVo> list = new ArrayList<>();

    @ApiModelProperty(value = "总记录数")
    private long total;

    @ApiModelProperty(value = "当前页码")
    private int pageNum;

    @ApiModelProperty(value = "每页数量")
    private int pageSize;

    @ApiModelProperty(value = "是否还有下一页")
    private boolean hasMore;
}
