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
@ApiModel(value = "DdRefundDetailResp")
public class DdRefundDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @ApiModelProperty(value = "退款单号", required = true)
        private String refundNo;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "关联订单ID")
        private Long orderId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "申请人移动端用户ID")
        private Long userId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "申请退款金额（分）")
        private Long refundAmountCent;

        @ApiModelProperty(value = "退款原因", required = true)
        private String reason;

        @ApiModelProperty(value = "退款说明")
        private String description;

        @ApiModelProperty(value = "退款凭证图片相对路径JSON数组")
        private String imageUrls;

        @ApiModelProperty(value = "退款状态：0待审核，1审核通过，2审核拒绝，3已退款", required = true)
        private Integer status;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "审核人后台用户ID")
        private Long auditBy;

        @ApiModelProperty(value = "审核时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date auditTime;

        @ApiModelProperty(value = "审核意见")
        private String auditRemark;

        @ApiModelProperty(value = "退款完成时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date refundTime;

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
