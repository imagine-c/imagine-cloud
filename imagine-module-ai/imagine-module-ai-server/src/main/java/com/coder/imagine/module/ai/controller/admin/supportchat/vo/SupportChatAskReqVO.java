package com.coder.imagine.module.ai.controller.admin.supportchat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

@Schema(description = "管理后台 - 客服提问 Request VO")
@Data
public class SupportChatAskReqVO {

    @Schema(description = "用户问题", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "问题不能为空")
    @Size(max = 2000, message = "问题不能超过 2000 个字符")
    private String question;

    @Schema(description = "当前会话最近的已完成问答，按时间正序排列")
    @Valid
    @NotNull
    @Size(max = 4, message = "客服最多接收最近四轮对话")
    private List<@NotNull HistoryTurn> history = List.of();

    @Schema(description = "用于理解追问的历史轮次，业务明细可以省略")
    @Data
    public static class HistoryTurn {

        @Schema(description = "此前用户的提问")
        @NotBlank
        @Size(max = 2000)
        private String question;

        @Schema(description = "此前客服的简短澄清或选库提示")
        @Size(max = 1500)
        private String answer;
    }

}
