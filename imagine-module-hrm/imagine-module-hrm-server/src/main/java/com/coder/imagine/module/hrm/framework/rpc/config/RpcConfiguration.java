package com.coder.imagine.module.hrm.framework.rpc.config;

import com.coder.imagine.module.bpm.api.task.BpmProcessInstanceApi;
import com.coder.imagine.module.system.api.dept.DeptApi;
import com.coder.imagine.module.system.api.logger.OperateLogApi;
import com.coder.imagine.module.system.api.notify.NotifyMessageSendApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "hrmRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {AdminUserApi.class, DeptApi.class, OperateLogApi.class,
        NotifyMessageSendApi.class, BpmProcessInstanceApi.class})
public class RpcConfiguration {
}
