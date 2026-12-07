package com.coder.imagine.module.infra.api.logger;

import com.coder.imagine.framework.common.biz.infra.logger.ApiErrorLogCommonApi;
import com.coder.imagine.framework.common.biz.infra.logger.dto.ApiErrorLogCreateReqDTO;
import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.module.infra.service.logger.ApiErrorLogService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;

@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class ApiErrorLogApiImpl implements ApiErrorLogCommonApi {

    @Resource
    private ApiErrorLogService apiErrorLogService;

    @Override
    public CommonResult<Boolean> createApiErrorLog(ApiErrorLogCreateReqDTO createDTO) {
        apiErrorLogService.createApiErrorLog(createDTO);
        return success(true);
    }

}
