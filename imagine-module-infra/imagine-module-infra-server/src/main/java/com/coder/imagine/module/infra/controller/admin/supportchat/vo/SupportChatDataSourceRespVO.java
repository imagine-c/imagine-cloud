package com.coder.imagine.module.infra.controller.admin.supportchat.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;

@Schema(description = "管理后台 - 客服可选数据源")
@Getter
@AllArgsConstructor
public class SupportChatDataSourceRespVO {

    @Schema(description = "已登记的数据源编号")
    private final Long id;

    @Schema(description = "数据源名称")
    private final String name;

    @Schema(description = "客服输出过滤用的物理库名")
    private final String databaseName;

    @Schema(description = "开放的预置工具权限，0 无、1 个人资料、2 站内信、3 两者")
    private final Integer scope;

    @Schema(description = "用于按问题匹配数据源的业务查询范围说明", example = "员工账号、部门归属、站内消息")
    private final String queryScopeDescription;

    @Schema(description = "管理员明确授权的自定义业务名称或精确表名")
    private final List<String> businessScopes;

}
