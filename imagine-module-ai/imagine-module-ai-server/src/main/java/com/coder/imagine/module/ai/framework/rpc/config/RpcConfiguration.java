package com.coder.imagine.module.ai.framework.rpc.config;

import com.coder.imagine.module.infra.api.file.FileApi;
import com.coder.imagine.module.system.api.permission.PermissionApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "aiRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {FileApi.class, AdminUserApi.class, PermissionApi.class})
public class RpcConfiguration {
}
