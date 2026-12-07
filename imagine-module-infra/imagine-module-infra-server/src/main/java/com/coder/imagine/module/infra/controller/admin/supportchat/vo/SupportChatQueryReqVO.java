package com.coder.imagine.module.infra.controller.admin.supportchat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "管理后台 - 客服执行已授权的只读查询")
@Data
public class SupportChatQueryReqVO {

    @Schema(description = "已登记且对客服开放的数据源编号", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotNull
    @Positive
    private Long dataSourceId;

    @Schema(description = "只读工具名", requiredMode = Schema.RequiredMode.REQUIRED, example = "my_profile")
    @NotBlank
    private String tool;

    @Schema(description = "业务查询工具使用的授权项，须与目录中的名称完全一致")
    private String businessScope;

    @Schema(description = "业务查询操作，list 返回列表，count 返回数量，overview 返回总数及最近十条摘要")
    private String operation;

    @Schema(description = "用户明确指定的物理表名，用于核对已授权范围解析出的唯一表")
    private String expectedTable;

}
