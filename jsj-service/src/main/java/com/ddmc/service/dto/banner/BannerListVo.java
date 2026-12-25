package com.ddmc.service.dto.banner;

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
 * 轮播图列表行 / 详情（平台管理员）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "BannerListVo", description = "轮播图列表行")
public class BannerListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "轮播图ID")
    private Long id;

    @ApiModelProperty(value = "标题")
    private String title;

    @ApiModelProperty(value = "图片相对路径")
    private String imageUrl;

    @ApiModelProperty(value = "跳转类型：0不跳转，1商品详情，2商品分类")
    private Integer jumpType;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "目标商品SPU或分类ID")
    private Long targetId;

    @ApiModelProperty(value = "跳转目标名称（商品名称或分类名称）")
    private String targetName;

    @ApiModelProperty(value = "跳转目标是否有效（0不跳转或目标有效时为 true）")
    private Boolean targetValid;

    @ApiModelProperty(value = "排序值（升序）")
    private Integer sortOrder;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "创建时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;
}
