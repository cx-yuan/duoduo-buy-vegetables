package com.ddmc.netty.handler;

import com.ddmc.netty.protocol.MsgType;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Handler 工厂 — 根据 MsgType 路由到对应 Handler
 */
@Slf4j
@Component
public class ImHandlerFactory {

    @Autowired
    private List<IImHandler> handlers;

    private final Map<MsgType, IImHandler> handlerMap = new EnumMap<>(MsgType.class);

    @PostConstruct
    public void init() {
        for (IImHandler handler : handlers) {
            handlerMap.put(handler.supportType(), handler);
            log.info("注册 IM Handler: {} -> {}", handler.supportType(), handler.getClass().getSimpleName());
        }
    }

    public IImHandler getHandler(MsgType msgType) {
        return handlerMap.get(msgType);
    }
}
