package com.ddmc.service.dto.stock;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 库存流水列表行
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockLogListVo", description = "库存流水列表行")
public class StockLogListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "流水ID")
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "SKU编码")
    private String skuCode;

    @ApiModelProperty(value = "SKU名称")
    private String skuName;

    @ApiModelProperty(value = "规格组合")
    private String specText;

    @ApiModelProperty(value = "变动类型：1初始化，2入库，3盘点调整，4下单扣减，5取消返还，6退款返还")
    private Integer changeType;

    @ApiModelProperty(value = "变动前库存")
    private Integer beforeQuantity;

    @ApiModelProperty(value = "变动数量（增加为正数，减少为负数）")
    private Integer changeQuantity;

    @ApiModelProperty(value = "变动后库存")
    private Integer afterQuantity;

    @ApiModelProperty(value = "变动原因")
    private String remark;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "操作人ID")
    private Long createBy;

    @ApiModelProperty(value = "操作人类型：1后台用户，2消费者")
    private Integer operatorType;

    @ApiModelProperty(value = "操作人名称")
    private String operatorName;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "关联订单ID")
    private Long orderId;

    @ApiModelProperty(value = "关联订单号")
    private String orderNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "操作时间")
    private Date createTime;
}
