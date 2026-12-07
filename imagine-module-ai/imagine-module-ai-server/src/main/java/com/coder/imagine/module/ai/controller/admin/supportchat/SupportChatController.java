package com.coder.imagine.module.ai.controller.admin.supportchat;

import com.coder.imagine.framework.apilog.core.annotation.ApiAccessLog;
import com.coder.imagine.framework.common.exception.ServiceException;
import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.module.ai.controller.admin.supportchat.vo.SupportChatAskReqVO;
import com.coder.imagine.module.ai.service.supportchat.SupportChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;
import static com.coder.imagine.module.ai.enums.ErrorCodeConstants.SUPPORT_CHAT_MODEL_FAILED;

/** 登录用户的智能客服问答入口。 */
@Tag(name = "管理后台 - 智能客服")
@RestController
@RequestMapping("/ai/support-chat")
public class SupportChatController {

    @Resource
    private SupportChatService supportChatService;

    @PostMapping(value = "/ask-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "向智能客服提问并逐段接收回复")
    @PreAuthorize("isAuthenticated()")
    @ApiAccessLog(requestEnable = false, sanitizeKeys = {"question", "history"})
    public Flux<ServerSentEvent<CommonResult<String>>> askStream(
            @Valid @RequestBody SupportChatAskReqVO reqVO, HttpServletResponse response) {
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
        response.setHeader("X-Accel-Buffering", "no");
        // 只有正常结束才发送 done，模型或 MCP 中途失败时保留前端已收到的文字。
        return supportChatService.stream(reqVO.getQuestion().trim(), reqVO.getHistory())
                .map(delta -> event("delta", success(delta)))
                .concatWithValues(event("done", success(null)))
                .onErrorResume(cause -> Flux.just(event("error", cause instanceof ServiceException
                        ? CommonResult.error((ServiceException) cause) : CommonResult.error(SUPPORT_CHAT_MODEL_FAILED))));
    }

    private static ServerSentEvent<CommonResult<String>> event(String name, CommonResult<String> payload) {
        return ServerSentEvent.builder(payload).event(name).build();
    }

}
