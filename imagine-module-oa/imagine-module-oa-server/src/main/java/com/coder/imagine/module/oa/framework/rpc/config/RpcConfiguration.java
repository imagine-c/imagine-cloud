package com.coder.imagine.module.oa.framework.rpc.config;

import com.coder.imagine.module.bpm.api.task.BpmProcessInstanceApi;
import com.coder.imagine.module.infra.api.file.FileApi;
import com.coder.imagine.module.system.api.dept.DeptApi;
import com.coder.imagine.module.system.api.dict.DictDataApi;
import com.coder.imagine.module.system.api.notify.NotifyMessageSendApi;
import com.coder.imagine.module.system.api.permission.PermissionApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "oaRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {BpmProcessInstanceApi.class, FileApi.class, DeptApi.class, DictDataApi.class,
        NotifyMessageSendApi.class, PermissionApi.class, AdminUserApi.class})
public class RpcConfiguration {
}
