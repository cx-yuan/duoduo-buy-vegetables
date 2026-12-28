package com.ddmc.service.dto.refund;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 售后退款凭证文件（受控预览内部返回对象，不直接作为 JSON 输出）
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundProofFileVo {

    private byte[] content;

    private String contentType;
}
