package com.coder.imagine.module.iot.framework.rpc.config;

import com.coder.imagine.module.system.api.mail.MailSendApi;
import com.coder.imagine.module.system.api.notify.NotifyMessageSendApi;
import com.coder.imagine.module.system.api.sms.SmsSendApi;
import com.coder.imagine.module.system.api.user.AdminUserApi;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Configuration;

@Configuration(value = "iotRpcConfiguration", proxyBeanMethods = false)
@EnableFeignClients(clients = {
        AdminUserApi.class, SmsSendApi.class, MailSendApi.class, NotifyMessageSendApi.class
})
public class RpcConfiguration {
}
