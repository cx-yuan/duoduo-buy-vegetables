package com.ddmc.service.dto.im;

import lombok.Data;

@Data
public class SingleChatCommand {

    private Long receiverId;
    private Integer msgType;
    private String content;
    private String clientMsgId;
    private String extra;
}
