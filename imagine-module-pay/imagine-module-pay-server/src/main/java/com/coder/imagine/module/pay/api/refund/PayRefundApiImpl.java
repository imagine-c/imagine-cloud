package com.coder.imagine.module.pay.api.refund;

import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.common.util.object.BeanUtils;
import com.coder.imagine.module.pay.api.refund.dto.PayRefundCreateReqDTO;
import com.coder.imagine.module.pay.api.refund.dto.PayRefundRespDTO;
import com.coder.imagine.module.pay.convert.refund.PayRefundConvert;
import com.coder.imagine.module.pay.dal.dataobject.refund.PayRefundDO;
import com.coder.imagine.module.pay.service.refund.PayRefundService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import jakarta.annotation.Resource;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;

@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class PayRefundApiImpl implements PayRefundApi {

    @Resource
    private PayRefundService payRefundService;

    @Override
    public CommonResult<Long> createRefund(PayRefundCreateReqDTO reqDTO) {
        return success(payRefundService.createRefund(reqDTO));
    }

    @Override
    public CommonResult<PayRefundRespDTO> getRefund(Long id) {
        PayRefundDO refund = payRefundService.getRefund(id);
        return success(BeanUtils.toBean(refund, PayRefundRespDTO.class));
    }

}
