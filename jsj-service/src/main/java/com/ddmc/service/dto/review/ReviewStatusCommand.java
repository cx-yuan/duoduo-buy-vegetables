package com.ddmc.service.dto.review;

import com.ddmc.service.util.StrictIntegerDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 后台评价展示状态修改入参（仅允许修改展示状态 0隐藏/1显示）
 */
@Getter
@Setter
@NoArgsConstructor
public class ReviewStatusCommand {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long reviewId;

    /** 展示状态：0隐藏 1显示（仅接受 JSON 整数，小数/字符串/布尔等非法类型在反序列化阶段直接拒绝） */
    @JsonDeserialize(using = StrictIntegerDeserializer.class)
    private Integer status;

    /** 操作人（当前登录后台账号ID，由控制器注入） */
    private Long operatorId;
}
