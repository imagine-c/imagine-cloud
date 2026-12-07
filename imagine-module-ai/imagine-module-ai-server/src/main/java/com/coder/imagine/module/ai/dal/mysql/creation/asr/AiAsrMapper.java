package com.coder.imagine.module.ai.dal.mysql.creation.asr;

import com.coder.imagine.framework.common.pojo.PageParam;
import com.coder.imagine.framework.common.pojo.PageResult;
import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.ai.controller.admin.creation.asr.vo.AiAsrPageReqVO;
import com.coder.imagine.module.ai.dal.dataobject.creation.asr.AiAsrDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 语音识别 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AiAsrMapper extends BaseMapperX<AiAsrDO> {

    default PageResult<AiAsrDO> selectPage(AiAsrPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiAsrDO>()
                .eqIfPresent(AiAsrDO::getUserId, reqVO.getUserId())
                .eqIfPresent(AiAsrDO::getPlatform, reqVO.getPlatform())
                .eqIfPresent(AiAsrDO::getStatus, reqVO.getStatus())
                .likeIfPresent(AiAsrDO::getFileName, reqVO.getFileName())
                .betweenIfPresent(AiAsrDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(AiAsrDO::getId));
    }

    default PageResult<AiAsrDO> selectPageByUserId(Long userId, PageParam reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiAsrDO>()
                .eq(AiAsrDO::getUserId, userId)
                .orderByDesc(AiAsrDO::getId));
    }

}
