package com.ddmc.service.dto.mall;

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
 * 消费者端商品评价（仅未删除且展示状态为显示的评价，不暴露消费者敏感信息）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallReviewVo", description = "商品评价展示项")
public class MallReviewVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "评价ID")
    private Long id;

    @ApiModelProperty(value = "评分：1-5星")
    private Integer score;

    @ApiModelProperty(value = "评价内容")
    private String content;

    @ApiModelProperty(value = "评价人昵称（脱敏）")
    private String reviewerName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "评价时间")
    private Date createTime;
}
