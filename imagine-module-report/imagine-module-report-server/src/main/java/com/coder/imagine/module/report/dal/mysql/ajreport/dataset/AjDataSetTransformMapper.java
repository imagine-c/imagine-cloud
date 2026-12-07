package com.coder.imagine.module.report.dal.mysql.ajreport.dataset;

import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.report.dal.dataobject.ajreport.dataset.AjDataSetTransformDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * AJ 数据集数据转换 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AjDataSetTransformMapper extends BaseMapperX<AjDataSetTransformDO> {

    default List<AjDataSetTransformDO> selectListBySetCode(String setCode) {
        return selectList(new LambdaQueryWrapperX<AjDataSetTransformDO>()
                .eq(AjDataSetTransformDO::getSetCode, setCode)
                .orderByAsc(AjDataSetTransformDO::getSort)
                .orderByAsc(AjDataSetTransformDO::getId));
    }

    default int deleteBySetCode(String setCode) {
        return delete(AjDataSetTransformDO::getSetCode, setCode);
    }

}
