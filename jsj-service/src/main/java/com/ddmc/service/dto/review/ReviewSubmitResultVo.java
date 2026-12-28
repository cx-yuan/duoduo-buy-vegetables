package com.ddmc.service.dto.review;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 提交评价结果
 */
@Getter
@Setter
@NoArgsConstructor
public class ReviewSubmitResultVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long reviewId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    private Integer score;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
