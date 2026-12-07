package com.coder.imagine.module.report.dal.mysql.ajreport.datasource;

import com.coder.imagine.framework.common.pojo.PageResult;
import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.report.controller.admin.ajreport.datasource.vo.AjDataSourcePageReqVO;
import com.coder.imagine.module.report.dal.dataobject.ajreport.datasource.AjDataSourceDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

/**
 * AJ 数据源 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AjDataSourceMapper extends BaseMapperX<AjDataSourceDO> {

    default PageResult<AjDataSourceDO> selectPage(AjDataSourcePageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AjDataSourceDO>()
                .likeIfPresent(AjDataSourceDO::getCode, reqVO.getCode())
                .likeIfPresent(AjDataSourceDO::getName, reqVO.getName())
                .eqIfPresent(AjDataSourceDO::getType, reqVO.getType())
                .orderByDesc(AjDataSourceDO::getUpdateTime)
                .orderByDesc(AjDataSourceDO::getId));
    }

    default AjDataSourceDO selectByCode(String code) {
        return selectOne(AjDataSourceDO::getCode, code);
    }

    default List<AjDataSourceDO> selectList(Integer status, Collection<String> types) {
        return selectList(new LambdaQueryWrapperX<AjDataSourceDO>()
                .eq(AjDataSourceDO::getStatus, status)
                .in(AjDataSourceDO::getType, types)
                .orderByDesc(AjDataSourceDO::getUpdateTime)
                .orderByDesc(AjDataSourceDO::getId));
    }

}
