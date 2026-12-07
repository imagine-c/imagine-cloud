package com.coder.imagine.framework.env.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 环境配置
 *
 * @author imagine源码
 */
@ConfigurationProperties(prefix = "imagine.env")
@Data
public class EnvProperties {

    public static final String TAG_KEY = "imagine.env.tag";

    /**
     * 环境标签
     */
    private String tag;

}
