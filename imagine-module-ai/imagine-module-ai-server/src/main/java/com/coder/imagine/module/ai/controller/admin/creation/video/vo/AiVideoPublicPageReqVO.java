package com.coder.imagine.module.ai.controller.admin.creation.video.vo;

import com.coder.imagine.framework.common.pojo.PageParam;
import com.coder.imagine.framework.common.validation.InEnum;
import com.coder.imagine.module.ai.enums.creation.video.AiVideoTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author imagine源码
 */
@Schema(description = "管理后台 - AI 视频公开作品分页 Request VO")
@Data
public class AiVideoPublicPageReqVO extends PageParam {

    @Schema(description = "创作类型", example = "1")
    @InEnum(AiVideoTypeEnum.class)
    private Integer type;

    @Schema(description = "提示词，模糊匹配", example = "橘猫")
    private String prompt;

}
