package com.ddmc.support.impl;

import com.ddmc.dto.wechat.WeChatSessionResult;
import com.ddmc.service.support.WeChatLoginSupport;
import com.ddmc.service.wechat.WeChatMiniService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

@Component
public class MiniWeChatLoginSupport implements WeChatLoginSupport {

    @Resource
    private WeChatMiniService weChatMiniService;

    @Override
    public WeChatSession getSessionByCode(String code) {
        WeChatSessionResult result = weChatMiniService.getOpenIdByCode(code);
        return new WeChatSession(result.getOpenId(), result.getUnionId());
    }
}
