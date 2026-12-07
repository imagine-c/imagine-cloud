package com.coder.imagine.module.report.dal.mysql.ajreport.dataset;

import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.report.dal.dataobject.ajreport.dataset.AjDataSetParamDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * AJ 数据集查询参数 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AjDataSetParamMapper extends BaseMapperX<AjDataSetParamDO> {

    default List<AjDataSetParamDO> selectListBySetCode(String setCode) {
        return selectList(new LambdaQueryWrapperX<AjDataSetParamDO>()
                .eq(AjDataSetParamDO::getSetCode, setCode)
                .orderByAsc(AjDataSetParamDO::getSort)
                .orderByAsc(AjDataSetParamDO::getId));
    }

    default int deleteBySetCode(String setCode) {
        return delete(AjDataSetParamDO::getSetCode, setCode);
    }

}
