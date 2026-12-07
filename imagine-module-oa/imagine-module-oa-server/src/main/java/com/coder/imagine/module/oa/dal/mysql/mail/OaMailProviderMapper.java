package com.coder.imagine.module.oa.dal.mysql.mail;

import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.oa.dal.dataobject.mail.OaMailProviderDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * OA 企业邮箱服务配置 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface OaMailProviderMapper extends BaseMapperX<OaMailProviderDO> {

    default List<OaMailProviderDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<OaMailProviderDO>()
                .eqIfPresent(OaMailProviderDO::getStatus, status)
                .orderByAsc(OaMailProviderDO::getId));
    }

}
