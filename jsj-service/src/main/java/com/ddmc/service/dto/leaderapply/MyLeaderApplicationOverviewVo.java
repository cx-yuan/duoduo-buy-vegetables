package com.ddmc.service.dto.leaderapply;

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
 * 消费者端「我的入驻申请」汇总：当前是否可申请 + 历次申请记录
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MyLeaderApplicationOverviewVo", description = "我的团长入驻申请汇总")
public class MyLeaderApplicationOverviewVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "当前是否允许提交新申请（不存在待审核或已通过的申请）")
    private Boolean canApply;

    @ApiModelProperty(value = "阻断重复申请的记录状态：0待审核，1已通过；为空表示无阻断记录")
    private Integer blockingStatus;

    @ApiModelProperty(value = "本人历次申请记录（按申请时间倒序）")
    private List<MyLeaderApplicationVo> applications = new ArrayList<>();
}
