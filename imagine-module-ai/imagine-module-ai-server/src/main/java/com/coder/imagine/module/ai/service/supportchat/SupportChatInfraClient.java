package com.coder.imagine.module.ai.service.supportchat;

import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.security.config.SecurityProperties;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.framework.security.core.util.SecurityFrameworkUtils;
import com.coder.imagine.framework.web.config.WebProperties;
import com.coder.imagine.framework.web.core.util.WebFrameworkUtils;
import com.coder.imagine.module.infra.enums.ApiConstants;
import com.google.common.collect.ImmutableMap;
import lombok.Data;
import org.springframework.cloud.client.loadbalancer.reactive.LoadBalancedExchangeFilterFunction;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;

import static com.coder.imagine.framework.common.exception.enums.GlobalErrorCodeConstants.UNAUTHORIZED;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.coder.imagine.module.ai.enums.ErrorCodeConstants.SUPPORT_CHAT_MCP_FAILED;

/** 通过服务发现访问 infra 的客服数据源目录和固定查询接口。 */
@Component
public class SupportChatInfraClient {

    private final WebClient http;
    private final SecurityProperties security;

    public SupportChatInfraClient(WebClient.Builder builder, LoadBalancedExchangeFilterFunction loadBalancer,
                                  WebProperties web, SecurityProperties security) {
        this.security = security;
        this.http = builder.clone().filter(loadBalancer)
                .baseUrl("http://" + ApiConstants.NAME + web.getAdminApi().getPrefix() + "/infra/support-chat").build();
    }

    /** 当前用户可用的连接和业务范围，物理库名仅用于过滤客服回复。 */
    @Data
    public static class DataSource {
        private Long id;
        private String name;
        private String databaseName;
        private int scope;
        private String queryScopeDescription;
        // 老版本目录没有此字段，继续仅开放原有的个人资料和站内信工具。
        private List<String> businessScopes = List.of();
    }

    /** 在 Servlet 线程取出本次登录身份，异步调用只向固定 infra 服务转发。 */
    HttpHeaders authorization(HttpServletRequest request, LoginUser user) {
        String token = SecurityFrameworkUtils.obtainAuthorization(request, security.getTokenHeader(), security.getTokenParameter());
        if (!StringUtils.hasText(token)) {
            throw exception(UNAUTHORIZED);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set(security.getTokenHeader(), "Bearer " + token);
        if (user.getTenantId() != null) {
            headers.set(WebFrameworkUtils.HEADER_TENANT_ID, user.getTenantId().toString());
        }
        return headers;
    }

    Mono<List<DataSource>> list(HttpHeaders headers) {
        return http.get().uri("/data-sources").headers(outgoing -> outgoing.addAll(headers))
                .retrieve().bodyToMono(new ParameterizedTypeReference<CommonResult<List<DataSource>>>() {})
                .map(CommonResult::getCheckedData).switchIfEmpty(Mono.error(() -> exception(SUPPORT_CHAT_MCP_FAILED)));
    }

    Mono<String> query(HttpHeaders headers, Long dataSourceId, String tool, String businessScope,
                       String operation, String expectedTable) {
        ImmutableMap.Builder<String, Object> body = ImmutableMap.<String, Object>builder()
                .put("dataSourceId", dataSourceId).put("tool", tool);
        if (businessScope != null) {
            // 范围来自授权目录，查询方式只使用已校验的固定操作。
            body.put("businessScope", businessScope).put("operation", operation);
            if (expectedTable != null) {
                // 用于核对授权范围解析出的实际表名，不参与表选择。
                body.put("expectedTable", expectedTable);
            }
        }
        return http.post().uri("/query").headers(outgoing -> outgoing.addAll(headers))
                .contentType(MediaType.APPLICATION_JSON).bodyValue(body.build())
                .retrieve().bodyToMono(new ParameterizedTypeReference<CommonResult<String>>() {})
                .map(CommonResult::getCheckedData).switchIfEmpty(Mono.error(() -> exception(SUPPORT_CHAT_MCP_FAILED)));
    }
}
