package com.coder.imagine.module.ai.framework.ai.core.websearch;

import com.coder.imagine.framework.common.util.json.JsonUtils;
import com.coder.imagine.module.ai.framework.ai.core.webserch.AiWebFetchResponse;
import com.coder.imagine.module.ai.framework.ai.core.webserch.AiWebSearchRequest;
import com.coder.imagine.module.ai.framework.ai.core.webserch.AiWebSearchResponse;
import com.coder.imagine.module.ai.framework.ai.core.webserch.bocha.AiBoChaWebSearchClient;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * {@link AiBoChaWebSearchClient} 集成测试类
 *
 * @author imagine源码
 */
public class AiBoChaWebSearchClientTest {

    private final AiBoChaWebSearchClient webSearchClient = new AiBoChaWebSearchClient(
            "sk-40500e52840f4d24b956d0b1d80d9abe");

    @Test
    @Disabled
    public void testSearch() {
        AiWebSearchRequest request = new AiWebSearchRequest()
                .setQuery("阿里巴巴")
                .setCount(3);
        AiWebSearchResponse response = webSearchClient.search(request);
        System.out.println(JsonUtils.toJsonPrettyString(response));
    }

    @Test
    @Disabled
    public void testFetch() {
        AiWebFetchResponse response = webSearchClient.fetch("https://www.iocoder.cn");
        System.out.println(JsonUtils.toJsonPrettyString(response));
    }

}