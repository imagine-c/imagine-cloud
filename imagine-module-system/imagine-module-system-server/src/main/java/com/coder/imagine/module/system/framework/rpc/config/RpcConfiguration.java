package com.coder.imagine.module.system.framework.rpc.config;

import com.coder.imagine.module.infra.api.config.ConfigApi;
import com.coder.imagine.module.infra.api.file.FileApi;
import com.coder.imagine.module.infra.api.sse.SseSenderApi;
import com.coder.imagine.module.infra.api.websocket.WebSocketSenderApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "systemRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {FileApi.class, WebSocketSenderApi.class, SseSenderApi.class, ConfigApi.class})
public class RpcConfiguration {
}
