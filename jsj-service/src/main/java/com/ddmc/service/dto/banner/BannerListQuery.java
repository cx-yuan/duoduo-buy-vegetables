package com.ddmc.service.dto.banner;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 轮播图列表查询条件（平台管理员）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "BannerListQuery", description = "轮播图列表查询条件")
public class BannerListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "标题（模糊匹配）")
    private String title;

    @ApiModelProperty(value = "跳转类型：0不跳转，1商品详情，2商品分类")
    private Integer jumpType;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;
}
