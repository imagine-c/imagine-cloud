package com.coder.imagine.module.fms.framework.rpc.config;

import com.coder.imagine.module.infra.api.file.FileApi;
import com.coder.imagine.module.system.api.dept.DeptApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "fmsRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {AdminUserApi.class, DeptApi.class, FileApi.class})
public class RpcConfiguration {
}
