package com.ddmc.service.dto.refund;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 后台退款审核入参（A14）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminRefundAuditCommand {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    /** 审核结果：1审核通过 2审核拒绝 */
    private Integer auditResult;

    /** 审核意见（审核拒绝必填，最长255字符） */
    private String auditRemark;

    /** 审核人（当前登录后台账号ID，由控制器注入） */
    private Long operatorId;
}
