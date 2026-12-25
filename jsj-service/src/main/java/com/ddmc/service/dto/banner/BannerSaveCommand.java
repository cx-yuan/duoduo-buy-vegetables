package com.ddmc.service.dto.banner;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 轮播图新增/编辑入参（平台管理员）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "BannerSaveCommand", description = "轮播图新增/编辑入参")
public class BannerSaveCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "轮播图ID，新增为空")
    private Long id;

    @ApiModelProperty(value = "标题")
    private String title;

    @ApiModelProperty(value = "图片相对路径（如 /profile/upload/...）")
    private String imageUrl;

    @ApiModelProperty(value = "跳转类型：0不跳转，1商品详情，2商品分类")
    private Integer jumpType;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "目标商品SPU或分类ID（跳转类型为0时忽略）")
    private Long targetId;

    @ApiModelProperty(value = "排序值（升序，0开始）")
    private Integer sortOrder;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
