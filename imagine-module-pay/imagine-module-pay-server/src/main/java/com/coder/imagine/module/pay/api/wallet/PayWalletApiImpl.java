package com.coder.imagine.module.pay.api.wallet;

import cn.hutool.core.lang.Assert;
import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.common.util.object.BeanUtils;
import com.coder.imagine.module.pay.api.wallet.dto.PayWalletAddBalanceReqDTO;
import com.coder.imagine.module.pay.api.wallet.dto.PayWalletRespDTO;
import com.coder.imagine.module.pay.dal.dataobject.wallet.PayWalletDO;
import com.coder.imagine.module.pay.enums.wallet.PayWalletBizTypeEnum;
import com.coder.imagine.module.pay.service.wallet.PayWalletService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import static com.coder.imagine.framework.common.pojo.CommonResult.*;

/**
 * 钱包 API 实现类
 *
 * @author jason
 */
@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class PayWalletApiImpl implements PayWalletApi {

    @Resource
    private PayWalletService payWalletService;

    @Override
    public CommonResult<Boolean> addWalletBalance(PayWalletAddBalanceReqDTO reqDTO) {
        // 创建或获取钱包
        PayWalletDO wallet = payWalletService.getOrCreateWallet(reqDTO.getUserId(), reqDTO.getUserType());
        Assert.notNull(wallet, "钱包({}/{})不存在", reqDTO.getUserId(), reqDTO.getUserType());

        // 增加余额
        PayWalletBizTypeEnum bizType = PayWalletBizTypeEnum.valueOf(reqDTO.getBizType());
        payWalletService.addWalletBalance(wallet.getId(), reqDTO.getBizId(), bizType, reqDTO.getPrice());
        return success(true);
    }

    @Override
    public CommonResult<PayWalletRespDTO> getOrCreateWallet(Long userId, Integer userType) {
        PayWalletDO wallet = payWalletService.getOrCreateWallet(userId, userType);
        return success(BeanUtils.toBean(wallet, PayWalletRespDTO.class));
    }

}
