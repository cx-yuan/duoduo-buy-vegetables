package com.ddmc.request.leaderapply;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 消费者提交团长入驻申请入参
 *
 * <p>仅包含申请人可填写的业务字段；审核状态、审核人、团长ID、自提点ID等管理字段由服务端维护，
 * 即使前端额外传入也不会被接收。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
public class SubmitLeaderApplicationReq implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 申请人姓名 */
    private String applicantName;

    /** 联系电话 */
    private String phone;

    /** 拟经营自提点名称 */
    private String pointName;

    /** 省份 */
    private String province;

    /** 城市 */
    private String city;

    /** 区县 */
    private String district;

    /** 详细地址 */
    private String address;

    /** 申请说明 */
    private String applyRemark;
}
