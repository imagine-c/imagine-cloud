package com.coder.imagine.module.ai.dal.mysql.creation.ocr;

import com.coder.imagine.framework.common.pojo.PageParam;
import com.coder.imagine.framework.common.pojo.PageResult;
import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.ai.controller.admin.creation.ocr.vo.AiOcrPageReqVO;
import com.coder.imagine.module.ai.dal.dataobject.creation.ocr.AiOcrDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 文字识别 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AiOcrMapper extends BaseMapperX<AiOcrDO> {

    default PageResult<AiOcrDO> selectPage(AiOcrPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiOcrDO>()
                .eqIfPresent(AiOcrDO::getUserId, reqVO.getUserId())
                .eqIfPresent(AiOcrDO::getPlatform, reqVO.getPlatform())
                .eqIfPresent(AiOcrDO::getStatus, reqVO.getStatus())
                .likeIfPresent(AiOcrDO::getFileName, reqVO.getFileName())
                .betweenIfPresent(AiOcrDO::getCreateTime, reqVO.getCreateTime())
                .orderByDesc(AiOcrDO::getId));
    }

    default PageResult<AiOcrDO> selectPageByUserId(Long userId, PageParam reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiOcrDO>()
                .eq(AiOcrDO::getUserId, userId)
                .orderByDesc(AiOcrDO::getId));
    }

}
