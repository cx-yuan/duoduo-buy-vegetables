package com.ddmc.service.dto.mall;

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
 * 消费者端轮播图（仅返回启用、未删除且跳转目标有效的轮播图）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ConsumerBannerVo", description = "消费者端轮播图")
public class ConsumerBannerVo implements Serializable {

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

    @ApiModelProperty(value = "跳转目标名称")
    private String targetName;

    @ApiModelProperty(value = "排序值（升序）")
    private Integer sortOrder;
}
