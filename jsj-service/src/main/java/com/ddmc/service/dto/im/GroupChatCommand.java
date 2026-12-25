package com.ddmc.service.dto.im;

import lombok.Data;

@Data
public class GroupChatCommand {

    private Long groupId;
    private Integer msgType;
    private String content;
    private String clientMsgId;
    private String extra;
}
