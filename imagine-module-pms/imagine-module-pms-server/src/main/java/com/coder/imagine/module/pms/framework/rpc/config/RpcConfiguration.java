package com.coder.imagine.module.pms.framework.rpc.config;

import com.coder.imagine.module.infra.api.file.FileApi;
import com.coder.imagine.module.system.api.dept.DeptApi;
import com.coder.imagine.module.system.api.notify.NotifyMessageSendApi;
import com.coder.imagine.module.system.api.permission.PermissionApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "pmsRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {AdminUserApi.class, DeptApi.class, PermissionApi.class,
        NotifyMessageSendApi.class, FileApi.class})
public class RpcConfiguration {
}
