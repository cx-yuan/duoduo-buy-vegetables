package com.ddmc.response;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import io.swagger.annotations.ApiModelProperty;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

/**
 *
 * @author 
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "DdProductStockLogDetailResp")
public class DdProductStockLogDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "商品SKU ID")
        private Long skuId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "关联订单ID")
        private Long orderId;

        @ApiModelProperty(value = "变动类型：1初始化，2入库，3盘点调整，4下单扣减，5取消返还，6退款返还", required = true)
        private Integer changeType;

        @ApiModelProperty(value = "变动数量，增加为正数，减少为负数", required = true)
        private Integer changeQuantity;

        @ApiModelProperty(value = "变动前库存", required = true)
        private Integer beforeQuantity;

        @ApiModelProperty(value = "变动后库存", required = true)
        private Integer afterQuantity;

        @ApiModelProperty(value = "变动原因")
        private String remark;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "操作人")
        private Long createBy;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "更新人")
        private Long updateBy;

        @ApiModelProperty(value = "创建时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date createTime;

        @ApiModelProperty(value = "更新时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date updateTime;

        @ApiModelProperty(value = "逻辑删除：0正常，1删除", required = true)
        private Integer isDelete;

        //=====================自定义字段=====================

        //id
        private List<String> idList;
}
