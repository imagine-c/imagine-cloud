package com.coder.imagine.module.report.framework.rpc.config;

import com.coder.imagine.module.infra.api.file.FileApi;
import com.coder.imagine.module.system.api.dict.DictDataApi;
import com.coder.imagine.module.system.api.permission.PermissionApi;
import com.coder.imagine.module.system.api.permission.RoleApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "reportRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {FileApi.class, PermissionApi.class, AdminUserApi.class, RoleApi.class, DictDataApi.class})
public class RpcConfiguration {
}
