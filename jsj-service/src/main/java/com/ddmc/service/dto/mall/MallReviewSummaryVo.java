package com.ddmc.service.dto.mall;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 商品评价汇总
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallReviewSummaryVo", description = "商品评价汇总")
public class MallReviewSummaryVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "评价数量")
    private Integer reviewCount;

    @ApiModelProperty(value = "平均分（未四舍五入，由服务层处理）")
    private Double avgScore;
}
