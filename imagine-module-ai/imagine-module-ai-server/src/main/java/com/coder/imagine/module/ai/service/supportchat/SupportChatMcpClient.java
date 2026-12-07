package com.coder.imagine.module.ai.service.supportchat;

import com.coder.imagine.framework.common.exception.ServiceException;
import com.coder.imagine.framework.common.util.json.JsonUtils;
import com.coder.imagine.framework.common.util.servlet.ServletUtils;
import com.coder.imagine.framework.security.config.SecurityProperties;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.framework.security.core.util.SecurityFrameworkUtils;
import com.coder.imagine.framework.web.config.WebProperties;
import com.coder.imagine.framework.web.core.util.WebFrameworkUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.netty.channel.ChannelOption;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.coder.imagine.framework.common.exception.enums.GlobalErrorCodeConstants.UNAUTHORIZED;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.coder.imagine.module.ai.enums.ErrorCodeConstants.SUPPORT_CHAT_MCP_FAILED;

/** 通过 WebClient 调用本机只读 MCP 服务，每次客服提问使用独立会话。 */
@Component
@Slf4j
public class SupportChatMcpClient {

    private static final JsonNodeFactory JSON = JsonNodeFactory.instance;
    private static final String PROTOCOL_VERSION = "2025-06-18";

    private final SecurityProperties security;
    private final WebProperties web;
    private final ServletWebServerApplicationContext context;
    private final WebClient http;

    public SupportChatMcpClient(SecurityProperties security, WebProperties web, ServletWebServerApplicationContext context,
                                WebClient.Builder builder) {
        this.security = security;
        this.web = web;
        this.context = context;
        HttpClient client = HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 2000)
                .responseTimeout(Duration.ofSeconds(15));
        this.http = builder.clone().clientConnector(new ReactorClientHttpConnector(client)).build();
    }

    /** 在 Servlet 请求线程捕获令牌和租户，后续异步工具调用只读取本次会话。 */
    public Session forCurrentRequest(String question, List<String> recentQuestions) {
        HttpServletRequest request = ServletUtils.getRequest();
        LoginUser user = SecurityFrameworkUtils.getLoginUser();
        if (request == null || user == null) {
            throw exception(UNAUTHORIZED);
        }
        String token = SecurityFrameworkUtils.obtainAuthorization(request, security.getTokenHeader(), security.getTokenParameter());
        if (!StringUtils.hasText(token)) {
            throw exception(UNAUTHORIZED);
        }
        HttpHeaders headers = new HttpHeaders();
        headers.set(security.getTokenHeader(), "Bearer " + token);
        if (user.getTenantId() != null) {
            headers.set(WebFrameworkUtils.HEADER_TENANT_ID, user.getTenantId().toString());
        }
        // 令牌仅发往本服务监听端口，不使用请求中的 Host 或转发地址。
        String endpoint = "http://127.0.0.1:" + context.getWebServer().getPort()
                + context.getServletContext().getContextPath() + web.getAdminApi().getPrefix() + "/ai/customer-service/mcp";
        return new Session(endpoint, headers, question, recentQuestions);
    }

    /** 单次客服提问的身份和 JSON-RPC 请求编号。 */
    public final class Session {

        private final String endpoint;
        private final HttpHeaders headers;
        private final String question;
        private final List<String> recentQuestions;
        private final AtomicInteger nextId = new AtomicInteger();

        private Session(String endpoint, HttpHeaders headers, String question, List<String> recentQuestions) {
            this.endpoint = endpoint;
            this.headers = headers;
            this.question = question;
            this.recentQuestions = List.copyOf(recentQuestions);
        }

        public Mono<JsonNode> listTools() {
            ObjectNode init = JSON.objectNode().put("protocolVersion", PROTOCOL_VERSION);
            init.putObject("capabilities");
            init.putObject("clientInfo").put("name", "imagine-support-chat").put("version", "1.0");
            // 协议版本协商成功后，先通知服务端，再获取允许的工具。
            return exchange("initialize", init, nextId.incrementAndGet())
                    .flatMap(server -> {
                        if (!PROTOCOL_VERSION.equals(server.path("protocolVersion").asText())) {
                            return Mono.error(exception(SUPPORT_CHAT_MCP_FAILED));
                        }
                        return exchange("notifications/initialized", JSON.objectNode(), null)
                                .then(exchange("tools/list", JSON.objectNode(), nextId.incrementAndGet()));
                    })
                    .filter(result -> result.path("tools").isArray() && !result.path("tools").isEmpty())
                    .switchIfEmpty(Mono.error(() -> exception(SUPPORT_CHAT_MCP_FAILED)));
        }

        public Mono<String> callTool(String name, String argumentsJson) {
            JsonNode arguments = JsonUtils.parseTreeQuietly(argumentsJson);
            if (arguments == null || !arguments.isObject()) {
                return Mono.error(exception(SUPPORT_CHAT_MCP_FAILED));
            }
            ObjectNode params = JSON.objectNode().put("name", name);
            params.set("arguments", arguments);
            // 只附带用户原话，服务端按当前授权目录核对；助手答复和模型参数均不能提供历史授权。
            ObjectNode meta = params.putObject("_meta").put("question", question);
            if (!recentQuestions.isEmpty()) {
                recentQuestions.forEach(meta.putArray("recentQuestions")::add);
            }
            return exchange("tools/call", params, nextId.incrementAndGet()).map(result -> {
                JsonNode data = result.path("content").path(0);
                if (result.path("isError").asBoolean() || !"text".equals(data.path("type").asText())
                        || !data.path("text").isTextual()) {
                    throw exception(SUPPORT_CHAT_MCP_FAILED);
                }
                return data.get("text").textValue();
            });
        }

        private Mono<JsonNode> exchange(String method, ObjectNode params, Integer id) {
            ObjectNode body = JSON.objectNode().put("jsonrpc", "2.0").put("method", method);
            body.set("params", params);
            if (id != null) {
                body.put("id", id.intValue());
            }
            return http.post().uri(endpoint).contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON, MediaType.TEXT_EVENT_STREAM)
                    .headers(outgoing -> {
                        outgoing.addAll(headers);
                        if (!"initialize".equals(method)) {
                            outgoing.set("MCP-Protocol-Version", PROTOCOL_VERSION);
                        }
                    })
                    .bodyValue(body)
                    .exchangeToMono(response -> {
                        // 通知无 id，MCP 服务端确认后返回 HTTP 202 空正文。
                        if (id == null && HttpStatus.ACCEPTED.equals(response.statusCode())) {
                            return Mono.<JsonNode>empty();
                        }
                        if (id == null || !response.statusCode().is2xxSuccessful()) {
                            log.warn("[exchange][本机 MCP 请求 {} 返回 HTTP {}]", method, response.statusCode().value());
                            return Mono.error(exception(SUPPORT_CHAT_MCP_FAILED));
                        }
                        return response.bodyToMono(JsonNode.class)
                                .filter(msg -> "2.0".equals(msg.path("jsonrpc").asText())
                                        && msg.path("id").asInt(-1) == id && msg.hasNonNull("result"))
                                .map(msg -> msg.get("result"))
                                .switchIfEmpty(Mono.error(() -> exception(SUPPORT_CHAT_MCP_FAILED)));
                    })
                    .onErrorMap(error -> !(error instanceof ServiceException), error -> {
                        log.warn("[exchange][本机 MCP 请求 {} 失败：{}]", method, error.getClass().getSimpleName());
                        return exception(SUPPORT_CHAT_MCP_FAILED);
                    });
        }
    }

}
