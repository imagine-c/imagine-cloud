package com.coder.imagine.module.infra.framework.file.config;

import com.coder.imagine.module.infra.framework.file.core.client.FileClientFactory;
import com.coder.imagine.module.infra.framework.file.core.client.FileClientFactoryImpl;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 文件配置类
 *
 * @author imagine源码
 */
@Configuration(proxyBeanMethods = false)
public class ImagineFileAutoConfiguration {

    @Bean
    public FileClientFactory fileClientFactory() {
        return new FileClientFactoryImpl();
    }

}
