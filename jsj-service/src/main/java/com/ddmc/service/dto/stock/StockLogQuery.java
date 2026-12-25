package com.ddmc.service.dto.stock;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 库存流水查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockLogQuery", description = "库存流水查询条件")
public class StockLogQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "商品名称（模糊匹配）")
    private String spuName;

    @ApiModelProperty(value = "SKU名称或编码（模糊匹配）")
    private String skuKeyword;

    @ApiModelProperty(value = "变动类型：1初始化，2入库，3盘点调整，4下单扣减，5取消返还，6退款返还")
    private Integer changeType;

    @ApiModelProperty(value = "关联订单（订单号模糊匹配或订单ID精确匹配）")
    private String orderKeyword;

    @ApiModelProperty(value = "SKU ID（从库存管理页“查看流水”进入时自动带入）")
    private Long skuId;

    @ApiModelProperty(value = "操作时间起（yyyy-MM-dd HH:mm:ss）")
    private String beginTime;

    @ApiModelProperty(value = "操作时间止（yyyy-MM-dd HH:mm:ss）")
    private String endTime;
}
