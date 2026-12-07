package com.coder.imagine.module.trade.convert.aftersale;

import com.coder.imagine.module.trade.dal.dataobject.aftersale.AfterSaleLogDO;
import com.coder.imagine.module.trade.service.aftersale.bo.AfterSaleLogCreateReqBO;
import org.mapstruct.Mapper;
import org.mapstruct.factory.Mappers;

@Mapper
public interface AfterSaleLogConvert {

    AfterSaleLogConvert INSTANCE = Mappers.getMapper(AfterSaleLogConvert.class);

    AfterSaleLogDO convert(AfterSaleLogCreateReqBO bean);

}
