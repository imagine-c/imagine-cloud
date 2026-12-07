package com.coder.imagine.module.iot.gateway.config;

import com.coder.imagine.module.iot.core.biz.IotDeviceCommonApi;
import com.coder.imagine.module.iot.gateway.protocol.IotProtocolManager;
import com.coder.imagine.module.iot.gateway.serialize.IotMessageSerializerManager;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * IoT 网关配置类
 *
 * @author imagine源码
 */
@Configuration
@EnableConfigurationProperties(IotGatewayProperties.class)
public class IotGatewayConfiguration {

    @Bean
    public IotMessageSerializerManager iotMessageSerializerManager() {
        return new IotMessageSerializerManager();
    }

    @Bean
    public IotProtocolManager iotProtocolManager(IotGatewayProperties gatewayProperties,
                                                 IotDeviceCommonApi deviceApi) {
        return new IotProtocolManager(gatewayProperties, deviceApi);
    }

}
