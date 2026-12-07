package com.coder.imagine.module.promotion.api.discount;

import com.coder.imagine.framework.common.pojo.CommonResult;
import com.coder.imagine.framework.common.util.object.BeanUtils;
import com.coder.imagine.module.promotion.api.discount.dto.DiscountProductRespDTO;
import com.coder.imagine.module.promotion.dal.dataobject.discount.DiscountProductDO;
import com.coder.imagine.module.promotion.service.discount.DiscountActivityService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;
import java.util.List;

import static com.coder.imagine.framework.common.pojo.CommonResult.success;

/**
 * 限时折扣 API 实现类
 *
 * @author imagine源码
 */
@RestController // 提供 RESTful API 接口，给 Feign 调用
@Validated
public class DiscountActivityApiImpl implements DiscountActivityApi {

    @Resource
    private DiscountActivityService discountActivityService;

    @Override
    public CommonResult<List<DiscountProductRespDTO>> getMatchDiscountProductListBySkuIds(Collection<Long> skuIds) {
        List<DiscountProductDO> list = discountActivityService.getMatchDiscountProductListBySkuIds(skuIds);
        return success(BeanUtils.toBean(list, DiscountProductRespDTO.class));
    }

}
