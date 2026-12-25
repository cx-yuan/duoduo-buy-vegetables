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
@ApiModel(value = "DdOrderDetailResp")
public class DdOrderDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @ApiModelProperty(value = "订单编号", required = true)
        private String orderNo;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "下单用户ID")
        private Long userId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "自提点ID")
        private Long pickupPointId;

        @ApiModelProperty(value = "自提点名称快照", required = true)
        private String pickupPointName;

        @ApiModelProperty(value = "自提点完整地址快照", required = true)
        private String pickupPointAddress;

        @ApiModelProperty(value = "自提点联系人快照", required = true)
        private String pickupContactName;

        @ApiModelProperty(value = "自提点联系电话快照", required = true)
        private String pickupContactPhone;

        @ApiModelProperty(value = "预计提货日期")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date pickupDate;

        @ApiModelProperty(value = "提货码")
        private String pickupCode;

        @ApiModelProperty(value = "商品总件数", required = true)
        private Integer totalQuantity;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "订单总金额（分）")
        private Long totalAmountCent;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "实际支付金额（分）")
        private Long paidAmountCent;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "已退款金额（分）")
        private Long refundAmountCent;

        @ApiModelProperty(value = "订单状态：0待支付，1待配送，2配送中，3待自提，4已完成，5已取消，6已退款", required = true)
        private Integer orderStatus;

        @ApiModelProperty(value = "支付状态：0未支付，1已支付，2已退款", required = true)
        private Integer payStatus;

        @ApiModelProperty(value = "支付时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date payTime;

        @ApiModelProperty(value = "发货时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date deliveryTime;

        @ApiModelProperty(value = "自提点收货时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date receiveTime;

        @ApiModelProperty(value = "完成时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date finishTime;

        @ApiModelProperty(value = "取消时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date cancelTime;

        @ApiModelProperty(value = "取消原因")
        private String cancelReason;

        @ApiModelProperty(value = "订单备注")
        private String remark;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "后台创建人")
        private Long createBy;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "后台更新人")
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
