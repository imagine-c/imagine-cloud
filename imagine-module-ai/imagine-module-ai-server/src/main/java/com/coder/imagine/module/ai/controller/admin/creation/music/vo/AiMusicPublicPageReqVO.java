package com.coder.imagine.module.ai.controller.admin.creation.music.vo;

import com.coder.imagine.framework.common.pojo.PageParam;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * AI 音乐市场分页 Request VO
 *
 * @author imagine源码
 */
@Schema(description = "管理后台 - AI 音乐市场分页 Request VO")
@Data
public class AiMusicPublicPageReqVO extends PageParam {

    @Schema(description = "音乐名称，模糊匹配", example = "夏夜晚风")
    private String title;

}
