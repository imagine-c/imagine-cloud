package com.coder.imagine.module.pms.dal.mysql.pm.workitem;

import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.pms.dal.dataobject.pm.workitem.PmsWorkItemLabelDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface PmsWorkItemLabelMapper extends BaseMapperX<PmsWorkItemLabelDO> {

    default List<PmsWorkItemLabelDO> selectListByName(String name) {
        return selectList(new LambdaQueryWrapperX<PmsWorkItemLabelDO>()
                .likeIfPresent(PmsWorkItemLabelDO::getName, name)
                .orderByAsc(PmsWorkItemLabelDO::getCreateTime)
                .orderByAsc(PmsWorkItemLabelDO::getId));
    }

}
