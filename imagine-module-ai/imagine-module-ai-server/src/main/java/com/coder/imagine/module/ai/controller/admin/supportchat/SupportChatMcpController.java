package com.coder.imagine.module.ai.controller.admin.supportchat;

import com.coder.imagine.framework.apilog.core.annotation.ApiAccessLog;
import com.coder.imagine.framework.common.enums.UserTypeEnum;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.framework.security.core.util.SecurityFrameworkUtils;
import com.coder.imagine.framework.tenant.core.util.TenantUtils;
import com.coder.imagine.module.ai.service.supportchat.SupportChatQueryService;
import com.coder.imagine.module.ai.service.supportchat.SupportChatQueryService.Query;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.NullNode;
import com.google.common.collect.ImmutableMap;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 管理后台个人客服使用的 mysql-mcp 服务端。采用无状态 Streamable HTTP，返回 JSON-RPC 消息。
 */
@Hidden
@RestController
@RequestMapping("/ai/customer-service/mcp")
@Slf4j
public class SupportChatMcpController {

    private static final List<String> VERSIONS = Arrays.asList("2025-11-25", "2025-06-18", "2025-03-26");

    @Resource
    private SupportChatQueryService queryService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ApiAccessLog(enable = false)
    public Mono<ResponseEntity<?>> handle(@RequestBody JsonNode message, HttpServletRequest request) {
        // 服务端直连使用当前会话的访问令牌。浏览器来源和网关身份透传头均不作为 MCP 身份来源。
        LoginUser user = SecurityFrameworkUtils.getLoginUser();
        if (request.getHeader(HttpHeaders.ORIGIN) != null
                || request.getHeader(SecurityFrameworkUtils.LOGIN_USER_HEADER) != null
                || user == null || !UserTypeEnum.ADMIN.getValue().equals(user.getUserType())
                || user.getId() == null || (TenantUtils.isTenantEnable() && user.getTenantId() == null)) {
            return Mono.just(ResponseEntity.status(HttpStatus.FORBIDDEN).build());
        }
        String version = request.getHeader("MCP-Protocol-Version");
        if (version != null && !VERSIONS.contains(version)) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        JsonNode id = message.path("id");
        if (!"2.0".equals(message.path("jsonrpc").asText()) || !message.path("method").isTextual()
                || !(id.isMissingNode() || id.isIntegralNumber() || id.isTextual())) {
            return Mono.just(error(NullNode.getInstance(), -32600, "无效的 JSON-RPC 请求"));
        }
        String method = message.get("method").textValue();
        if (id.isMissingNode()) {
            // MCP 通知无响应体。例如客户端在协商协议版本后发送 notifications/initialized。
            return Mono.just(method.startsWith("notifications/") ? ResponseEntity.accepted().build()
                    : ResponseEntity.badRequest().build());
        }
        JsonNode params = message.path("params");
        switch (method) {
            case "initialize":
                String requested = params.path("protocolVersion").asText();
                return Mono.just(result(id, ImmutableMap.of("protocolVersion", VERSIONS.contains(requested) ? requested : VERSIONS.get(0),
                        "capabilities", Collections.singletonMap("tools", Collections.emptyMap()),
                        "serverInfo", ImmutableMap.of("name", "mysql-mcp", "version", "1.0"))));
            case "ping":
                return Mono.just(result(id, Collections.emptyMap()));
            case "tools/list":
                return queryService.listTools(request, user)
                        .<ResponseEntity<?>>map(catalog -> result(id, catalog))
                        .onErrorResume(ex -> {
                            // 目录暂时不可用时仍可回答功能说明；实际数据查询在调用时重新校验权限。
                            log.warn("客服候选目录暂时不可用，异常类型 {}", ex.getClass().getSimpleName());
                            return Mono.just(result(id, Collections.singletonMap("tools", Query.definitions(List.of()))));
                        });
            case "tools/call":
                return callTool(id, params, request, user);
            default:
                return Mono.just(error(id, -32601, "不支持的 MCP 方法"));
        }
    }

    /** 此无状态服务没有独立 SSE 消息流。 */
    @GetMapping
    public ResponseEntity<Void> getStream() {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).allow(HttpMethod.POST).build();
    }

    private Mono<ResponseEntity<?>> callTool(JsonNode id, JsonNode params, HttpServletRequest request, LoginUser user) {
        Query query = Query.find(params.path("name").asText());
        JsonNode args = params.path("arguments");
        JsonNode source = args.path("sourceName");
        JsonNode question = params.path("_meta").path("question");
        // 库名来自用户点名或候选业务范围匹配，服务层会与当前用户可用的实际连接交叉核对。
        boolean business = query == Query.BUSINESS_RECORDS;
        if (query == null || !args.isObject() || args.size() != (business ? 3 : 1) || !(source.isNull() || source.isTextual())
                || !question.isTextual() || question.textValue().trim().isEmpty() || question.textValue().length() > 2000) {
            return Mono.just(error(id, -32602, "客服工具需要原问题和可为空的连接名称"));
        }
        JsonNode scope = args.path("businessScope");
        JsonNode operation = args.path("operation");
        if (business && (!scope.isTextual() || scope.textValue().isBlank()
                || !operation.isTextual() || !Query.BUSINESS_OPERATIONS.contains(operation.textValue()))) {
            return Mono.just(error(id, -32602, "业务记录查询需要授权范围以及 list、count 或 overview 操作"));
        }
        // 元数据只承载本次对话的最近四条用户原话。省略该字段的已有 MCP 客户端仍按单轮处理。
        JsonNode history = params.path("_meta").path("recentQuestions");
        List<String> recentQuestions = new ArrayList<>();
        if (!history.isMissingNode()) {
            if (!history.isArray() || history.size() > 4) {
                return Mono.just(error(id, -32602, "最多可携带四条历史用户问题"));
            }
            for (JsonNode entry : history) {
                if (!entry.isTextual() || entry.textValue().isBlank() || entry.textValue().length() > 2000) {
                    return Mono.just(error(id, -32602, "历史用户问题格式不正确"));
                }
                recentQuestions.add(entry.textValue());
            }
        }
        return queryService.execute(query, question.textValue(), recentQuestions, source.textValue(),
                        scope.textValue(), operation.textValue(), request, user)
                .<ResponseEntity<?>>map(text -> result(id, Collections.singletonMap("content",
                        Collections.singletonList(ImmutableMap.of("type", "text", "text", text)))))
                .onErrorResume(ex -> {
                    // 仅记录工具名和异常类型，连接、令牌和查询结果均不进入日志。
                    log.warn("客服只读查询 {} 失败，异常类型 {}", query.name(), ex.getClass().getSimpleName());
                    return Mono.just(result(id, ImmutableMap.of("isError", true, "content", Collections.singletonList(
                            ImmutableMap.of("type", "text", "text", "个人数据查询暂时不可用")))));
                });
    }

    private ResponseEntity<?> result(JsonNode id, Object data) {
        return ResponseEntity.ok(ImmutableMap.of("jsonrpc", "2.0", "id", id, "result", data));
    }

    private ResponseEntity<?> error(JsonNode id, int code, String message) {
        return ResponseEntity.ok(ImmutableMap.of("jsonrpc", "2.0", "id", id,
                "error", ImmutableMap.of("code", code, "message", message)));
    }

}
