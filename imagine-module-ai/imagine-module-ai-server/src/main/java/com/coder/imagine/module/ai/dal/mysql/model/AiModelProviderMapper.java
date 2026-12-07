package com.coder.imagine.module.ai.dal.mysql.model;

import com.coder.imagine.framework.common.pojo.PageResult;
import com.coder.imagine.framework.mybatis.core.mapper.BaseMapperX;
import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.module.ai.controller.admin.model.vo.provider.AiModelProviderPageReqVO;
import com.coder.imagine.module.ai.dal.dataobject.model.AiModelProviderDO;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI API 密钥 Mapper
 *
 * @author imagine源码
 */
@Mapper
public interface AiModelProviderMapper extends BaseMapperX<AiModelProviderDO> {

    default PageResult<AiModelProviderDO> selectPage(AiModelProviderPageReqVO reqVO) {
        return selectPage(reqVO, new LambdaQueryWrapperX<AiModelProviderDO>()
                .likeIfPresent(AiModelProviderDO::getName, reqVO.getName())
                .eqIfPresent(AiModelProviderDO::getPlatform, reqVO.getPlatform())
                .eqIfPresent(AiModelProviderDO::getStatus, reqVO.getStatus())
                .orderByDesc(AiModelProviderDO::getId));
    }

    default void updateForSave(AiModelProviderDO provider) {
        update(provider, new LambdaUpdateWrapper<AiModelProviderDO>().eq(AiModelProviderDO::getId, provider.getId())
                .set(provider.getUrl() == null, AiModelProviderDO::getUrl, null, JDBC_TYPE_VARCHAR)
                .set(provider.getHeaders() == null, AiModelProviderDO::getHeaders, null, JDBC_TYPE_VARCHAR)
                .set(provider.getRemark() == null, AiModelProviderDO::getRemark, null, JDBC_TYPE_VARCHAR)
                .set(provider.getAvatar() == null, AiModelProviderDO::getAvatar, null, JDBC_TYPE_VARCHAR));
    }

    default AiModelProviderDO selectFirstByPlatformAndStatus(String platform, Integer status) {
        return selectFirstOne(new LambdaQueryWrapperX<AiModelProviderDO>()
                .eq(AiModelProviderDO::getPlatform, platform)
                .eq(AiModelProviderDO::getStatus, status)
                .orderByAsc(AiModelProviderDO::getId));
    }

}