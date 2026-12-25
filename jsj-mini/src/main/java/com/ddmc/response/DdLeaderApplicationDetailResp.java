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
@ApiModel(value = "DdLeaderApplicationDetailResp")
public class DdLeaderApplicationDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "申请人移动端用户ID")
        private Long userId;

        @ApiModelProperty(value = "申请人姓名", required = true)
        private String applicantName;

        @ApiModelProperty(value = "联系电话", required = true)
        private String phone;

        @ApiModelProperty(value = "拟经营自提点名称", required = true)
        private String pointName;

        @ApiModelProperty(value = "省份", required = true)
        private String province;

        @ApiModelProperty(value = "城市", required = true)
        private String city;

        @ApiModelProperty(value = "区县", required = true)
        private String district;

        @ApiModelProperty(value = "拟经营自提点详细地址", required = true)
        private String address;

        @ApiModelProperty(value = "申请说明")
        private String applyRemark;

        @ApiModelProperty(value = "审核状态：0待审核，1通过，2拒绝", required = true)
        private Integer auditStatus;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "审核人后台用户ID")
        private Long auditBy;

        @ApiModelProperty(value = "审核时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date auditTime;

        @ApiModelProperty(value = "审核意见")
        private String auditRemark;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "审核通过后配置的团长ID")
        private Long leaderId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "审核通过后配置的自提点ID")
        private Long pickupPointId;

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
