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
 * 消费者端商品分页结果
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallProductPageVo", description = "商城商品分页结果")
public class MallProductPageVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "当前页商品列表")
    private List<MallProductCardVo> list = new ArrayList<>();

    @ApiModelProperty(value = "总记录数")
    private long total;

    @ApiModelProperty(value = "当前页码")
    private int pageNum;

    @ApiModelProperty(value = "每页数量")
    private int pageSize;

    @ApiModelProperty(value = "是否还有下一页")
    private boolean hasMore;
}
