package com.coder.imagine.module.iot.dal.mysql.opcuaserver;

import com.coder.imagine.framework.common.pojo.PageResult;
import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.iot.controller.admin.opcuaserver.vo.IotOpcUaServerConfigPageReqVO;
import com.coder.imagine.module.iot.dal.dataobject.opcuaserver.IotOpcUaServerConfigDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * IoT OPC UA Server 配置 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface IotOpcUaServerConfigMapper extends BaseMapperX<IotOpcUaServerConfigDO> {

    default PageResult<IotOpcUaServerConfigDO> selectPage(IotOpcUaServerConfigPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<IotOpcUaServerConfigDO>()
                .likeIfPresent(IotOpcUaServerConfigDO::getName, reqVO.getName())
                .eqIfPresent(IotOpcUaServerConfigDO::getStatus, reqVO.getStatus())
                .orderByDesc(IotOpcUaServerConfigDO::getId));
    }

    default IotOpcUaServerConfigDO selectByCredentialAlias(String credentialAlias) {
        return selectFirstOne(new LambdaQueryWrapperX<IotOpcUaServerConfigDO>()
                .eq(IotOpcUaServerConfigDO::getCredentialAlias, credentialAlias)
                .orderByAsc(IotOpcUaServerConfigDO::getId));
    }

    default List<IotOpcUaServerConfigDO> selectListByStatus(Integer status) {
        return selectList(new LambdaQueryWrapperX<IotOpcUaServerConfigDO>()
                .eq(IotOpcUaServerConfigDO::getStatus, status)
                .orderByAsc(IotOpcUaServerConfigDO::getId));
    }

}
