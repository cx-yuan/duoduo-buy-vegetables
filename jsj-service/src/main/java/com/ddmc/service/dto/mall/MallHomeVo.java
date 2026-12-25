package com.ddmc.service.dto.mall;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 消费者端商城首页聚合数据（C03）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallHomeVo", description = "商城首页数据")
public class MallHomeVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "轮播图（启用且跳转目标有效）")
    private List<ConsumerBannerVo> banners = new ArrayList<>();

    @ApiModelProperty(value = "商城公告（已启用，最新在前）")
    private List<MallNoticeListVo> notices = new ArrayList<>();

    @ApiModelProperty(value = "商品分类树（启用且上级分类均有效）")
    private List<MallCategoryVo> categories = new ArrayList<>();

    @ApiModelProperty(value = "推荐商品（已上架且推荐）")
    private List<MallProductCardVo> recommendProducts = new ArrayList<>();
}
