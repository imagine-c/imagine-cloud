package com.coder.imagine.module.promotion.controller.app.seckill;

import com.coder.imagine.framework.common.enums.CommonStatusEnum;
import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.module.promotion.controller.app.seckill.vo.config.AppSeckillConfigRespVO;
import com.coder.imagine.module.promotion.convert.seckill.SeckillConfigConvert;
import com.coder.imagine.module.promotion.dal.dataobject.seckill.SeckillConfigDO;
import com.coder.imagine.module.promotion.service.seckill.SeckillConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;

@Tag(name = "用户 App - 秒杀时间段")
@RestController
@RequestMapping("/promotion/seckill-config")
@Validated
public class AppSeckillConfigController {
    @Resource
    private SeckillConfigService configService;

    @GetMapping("/list")
    @Operation(summary = "获得秒杀时间段列表")
    @PermitAll
    public CommonResult<List<AppSeckillConfigRespVO>> getSeckillConfigList() {
        List<SeckillConfigDO> list = configService.getSeckillConfigListByStatus(CommonStatusEnum.ENABLE.getStatus());
        return success(SeckillConfigConvert.INSTANCE.convertList2(list));
    }

}
