package com.coder.imagine.module.infra.controller.admin.db.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "管理后台 - 数据源配置创建/修改 Request VO")
@Data
public class DataSourceConfigSaveReqVO {

    @Schema(description = "主键编号", example = "1024")
    private Long id;

    @Schema(description = "数据源名称", requiredMode = Schema.RequiredMode.REQUIRED, example = "test")
    @NotNull(message = "数据源名称不能为空")
    private String name;

    @Schema(description = "管理员授权的查询项；可填写预置项、业务名称或精确表名，使用逗号、顿号、分号或换行分隔；空字符串关闭", example = "本人资料、采购订单")
    @Size(max = 500, message = "客服查询范围不能超过 500 个字符")
    private String supportChatScopeText;

    @Schema(description = "业务查询范围说明，用于按问题匹配数据源；编辑时省略则保留，传空字符串则清空",
            example = "员工账号、部门归属、站内消息")
    @Size(max = 500, message = "业务查询范围说明不能超过 500 个字符")
    private String queryScopeDescription;

    @Schema(description = "数据源连接", requiredMode = Schema.RequiredMode.REQUIRED, example = "jdbc:mysql://127.0.0.1:3306/imagine-system")
    @NotNull(message = "数据源连接不能为空")
    private String url;

    @Schema(description = "用户名", requiredMode = Schema.RequiredMode.REQUIRED, example = "root")
    @NotNull(message = "用户名不能为空")
    private String username;

    @Schema(description = "密码；编辑已有连接且地址、用户名未变时可省略")
    private String password;

}
