package com.coder.imagine.module.ai.dal.mysql.creation.drama;

import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.ai.dal.dataobject.creation.drama.AiDramaMotionReferenceDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * AI 短剧动作参考 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AiDramaMotionReferenceMapper extends BaseMapperX<AiDramaMotionReferenceDO> {

    default List<AiDramaMotionReferenceDO> selectListByProjectId(Long projectId) {
        return selectList(new LambdaQueryWrapperX<AiDramaMotionReferenceDO>()
                .eq(AiDramaMotionReferenceDO::getProjectId, projectId)
                .orderByDesc(AiDramaMotionReferenceDO::getId));
    }

    default int deleteByProjectId(Long projectId) {
        return delete(AiDramaMotionReferenceDO::getProjectId, projectId);
    }

}
