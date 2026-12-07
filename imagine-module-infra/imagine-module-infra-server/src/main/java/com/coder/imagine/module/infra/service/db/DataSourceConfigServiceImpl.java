package com.coder.imagine.module.infra.service.db;

import com.coder.imagine.framework.common.util.object.BeanUtils;
import com.coder.imagine.framework.mybatis.core.util.JdbcUtils;
import com.coder.imagine.module.infra.controller.admin.db.vo.DataSourceConfigSaveReqVO;
import com.coder.imagine.module.infra.dal.dataobject.db.DataSourceConfigDO;
import com.coder.imagine.module.infra.dal.mysql.db.DataSourceConfigMapper;
import com.baomidou.dynamic.datasource.creator.DataSourceProperty;
import com.baomidou.dynamic.datasource.spring.boot.autoconfigure.DynamicDataSourceProperties;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.Objects;

import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;
import static com.coder.imagine.module.infra.enums.ErrorCodeConstants.DATA_SOURCE_CONFIG_NOT_EXISTS;
import static com.coder.imagine.module.infra.enums.ErrorCodeConstants.DATA_SOURCE_CONFIG_NOT_OK;

/**
 * 数据源配置 Service 实现类
 *
 * @author imagine源码
 */
@Service
@Validated
public class DataSourceConfigServiceImpl implements DataSourceConfigService {

    @Resource
    private DataSourceConfigMapper dataSourceConfigMapper;

    @Resource
    private DynamicDataSourceProperties dynamicDataSourceProperties;

    @Override
    public Long createDataSourceConfig(DataSourceConfigSaveReqVO createReqVO) {
        if (createReqVO.getPassword() == null) {
            throw invalidParamException("新增数据源时请填写密码");
        }
        DataSourceConfigDO config = BeanUtils.toBean(createReqVO, DataSourceConfigDO.class);
        applySupportChatScope(config);
        validateConnectionOK(config);

        // 插入
        dataSourceConfigMapper.insert(config);
        // 返回
        return config.getId();
    }

    @Override
    public void updateDataSourceConfig(DataSourceConfigSaveReqVO updateReqVO) {
        // 校验存在
        DataSourceConfigDO current = validateDataSourceConfigExists(updateReqVO.getId());
        DataSourceConfigDO updateObj = BeanUtils.toBean(updateReqVO, DataSourceConfigDO.class);
        boolean sameConnection = Objects.equals(current.getUrl(), updateObj.getUrl())
                && Objects.equals(current.getUsername(), updateObj.getUsername());
        // 只修改客服范围时沿用原密码；更换连接地址或账号必须重新提供密码。
        if (updateObj.getPassword() == null) {
            if (!sameConnection) {
                throw invalidParamException("修改数据库地址或用户名时请重新填写密码");
            }
            updateObj.setPassword(current.getPassword());
        }
        // 更换连接或账号时须重新授权；同一连接省略范围则沿用已有授权。
        if (!sameConnection && updateObj.getSupportChatScopeText() == null) {
            updateObj.setSupportChatScopeText("");
        }
        applySupportChatScope(updateObj);
        validateConnectionOK(updateObj);

        // 更新
        dataSourceConfigMapper.updateById(updateObj);
    }

    @Override
    public void deleteDataSourceConfig(Long id) {
        // 校验存在
        validateDataSourceConfigExists(id);
        // 删除
        dataSourceConfigMapper.deleteById(id);
    }

    @Override
    public void deleteDataSourceConfigList(List<Long> ids) {
        dataSourceConfigMapper.deleteByIds(ids);
    }

    private DataSourceConfigDO validateDataSourceConfigExists(Long id) {
        DataSourceConfigDO config = dataSourceConfigMapper.selectById(id);
        if (config == null) {
            throw exception(DATA_SOURCE_CONFIG_NOT_EXISTS);
        }
        return config;
    }

    @Override
    public DataSourceConfigDO getDataSourceConfig(Long id) {
        // 如果 id 为 0，默认为 master 的数据源
        if (Objects.equals(id, DataSourceConfigDO.ID_MASTER)) {
            return buildMasterDataSourceConfig();
        }
        // 从 DB 中读取
        return dataSourceConfigMapper.selectById(id);
    }

    @Override
    public List<DataSourceConfigDO> getDataSourceConfigList() {
        List<DataSourceConfigDO> result = dataSourceConfigMapper.selectList();
        // 补充 master 数据源
        result.add(0, buildMasterDataSourceConfig());
        return result;
    }

    private void applySupportChatScope(DataSourceConfigDO config) {
        String text = config.getSupportChatScopeText();
        if (text == null) {
            return;
        }
        SupportChatScope scope = SupportChatScope.resolve(text);
        if (scope.enabled() && (DataSourceConfigDO.ID_MASTER.equals(config.getId())
                || config.getUrl() == null || !config.getUrl().startsWith("jdbc:mysql:"))) {
            throw invalidParamException("客服查询仅支持登记的 MySQL 数据源");
        }
        config.setSupportChatScopeText(text.strip());
    }

    private void validateConnectionOK(DataSourceConfigDO config) {
        boolean success = JdbcUtils.isConnectionOK(config.getUrl(), config.getUsername(), config.getPassword());
        if (!success) {
            throw exception(DATA_SOURCE_CONFIG_NOT_OK);
        }
    }

    private DataSourceConfigDO buildMasterDataSourceConfig() {
        String primary = dynamicDataSourceProperties.getPrimary();
        DataSourceProperty dataSourceProperty = dynamicDataSourceProperties.getDatasource().get(primary);
        return new DataSourceConfigDO().setId(DataSourceConfigDO.ID_MASTER).setName(primary)
                .setUrl(dataSourceProperty.getUrl())
                .setUsername(dataSourceProperty.getUsername())
                .setPassword(dataSourceProperty.getPassword());
    }

}
