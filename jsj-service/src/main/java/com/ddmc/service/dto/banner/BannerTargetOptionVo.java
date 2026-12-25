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
 * 轮播图跳转目标选项（商品或分类，供管理端选择组件使用）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "BannerTargetOptionVo", description = "轮播图跳转目标选项")
public class BannerTargetOptionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "目标ID（商品SPU ID 或 分类ID）")
    private Long id;

    @ApiModelProperty(value = "目标名称")
    private String name;

    @ApiModelProperty(value = "目标编码（商品编码或分类编码）")
    private String code;
}
