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
@ApiModel(value = "DdProductSpuDetailResp")
public class DdProductSpuDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "分类ID")
        private Long categoryId;

        @ApiModelProperty(value = "SPU编码", required = true)
        private String spuCode;

        @ApiModelProperty(value = "商品名称", required = true)
        private String spuName;

        @ApiModelProperty(value = "商品副标题")
        private String subtitle;

        @ApiModelProperty(value = "品牌名称")
        private String brandName;

        @ApiModelProperty(value = "商品产地")
        private String originPlace;

        @ApiModelProperty(value = "储存类型：0未指定，1常温，2冷藏，3冷冻", required = true)
        private Integer storageType;

        @ApiModelProperty(value = "储存说明")
        private String storageDesc;

        @ApiModelProperty(value = "商品详情")
        private Object detailContent;

        @ApiModelProperty(value = "发布状态：0草稿，1已上架，2已下架", required = true)
        private Integer publishStatus;

        @ApiModelProperty(value = "是否推荐：0否，1是", required = true)
        private Integer isRecommend;

        @ApiModelProperty(value = "排序", required = true)
        private Integer sortOrder;

        @ApiModelProperty(value = "乐观锁版本号", required = true)
        private Integer version;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "创建人")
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

        @ApiModelProperty(value = "逻辑删除：0未删除，1已删除", required = true)
        private Integer isDelete;

        //=====================自定义字段=====================

        //id
        private List<String> idList;
}
