package com.coder.imagine.module.mes.framework.rpc.config;

import com.coder.imagine.module.system.api.dept.PostApi;
import com.coder.imagine.module.system.api.dict.DictDataApi;
import com.coder.imagine.module.system.api.permission.RoleApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "mesRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {AdminUserApi.class, PostApi.class, RoleApi.class, DictDataApi.class})
public class RpcConfiguration {
}
