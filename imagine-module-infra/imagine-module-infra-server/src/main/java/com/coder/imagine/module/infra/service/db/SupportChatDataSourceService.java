package com.coder.imagine.module.infra.service.db;

import com.coder.imagine.framework.mybatis.core.query.LambdaQueryWrapperX;
import com.coder.imagine.framework.security.core.LoginUser;
import com.coder.imagine.framework.tenant.core.util.TenantUtils;
import com.coder.imagine.module.infra.controller.admin.supportchat.vo.SupportChatDataSourceRespVO;
import com.coder.imagine.module.infra.controller.admin.supportchat.vo.SupportChatQueryReqVO;
import com.coder.imagine.module.infra.dal.dataobject.db.DataSourceConfigDO;
import com.coder.imagine.module.infra.dal.mysql.db.DataSourceConfigMapper;
import com.coder.imagine.module.infra.dal.mysql.db.SupportChatQueryRepository;
import com.coder.imagine.module.infra.dal.mysql.db.SupportChatQueryRepository.Tool;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriUtils;

import jakarta.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.coder.imagine.framework.common.exception.enums.GlobalErrorCodeConstants.FORBIDDEN;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;

/** 在管理员明确开放的连接及工具范围内，为客服提供本人的数据。 */
@Service
public class SupportChatDataSourceService {

    private static final Pattern MYSQL_DATABASE = Pattern.compile(
            "^jdbc:mysql:(?:[a-z+.-]+:)?//[^/?#]*/([^/?#]+)(?:[?#].*)?$", Pattern.CASE_INSENSITIVE);

    @Resource
    private DataSourceConfigMapper dataSourceConfigMapper;
    @Resource
    private DataSourceConfigService dataSourceConfigService;
    @Resource
    private SupportChatQueryRepository queryRepository;

    public List<SupportChatDataSourceRespVO> getDataSources() {
        // 目录仅读取登记连接的元数据，并按范围文本筛选已授权的连接。
        List<DataSourceConfigDO> configs = dataSourceConfigMapper.selectList(new LambdaQueryWrapperX<DataSourceConfigDO>()
                .select(DataSourceConfigDO::getId, DataSourceConfigDO::getName, DataSourceConfigDO::getUrl,
                        DataSourceConfigDO::getSupportChatScopeText, DataSourceConfigDO::getQueryScopeDescription)
                .gt(DataSourceConfigDO::getId, DataSourceConfigDO.ID_MASTER)
                .likeRight(DataSourceConfigDO::getUrl, "jdbc:mysql:")
                .orderByAsc(DataSourceConfigDO::getId));
        List<SupportChatDataSourceRespVO> sources = new ArrayList<>();
        for (DataSourceConfigDO config : configs) {
            SupportChatScope scope = SupportChatScope.resolve(config.getSupportChatScopeText());
            if (scope.enabled()) {
                sources.add(new SupportChatDataSourceRespVO(config.getId(), config.getName(), databaseName(config.getUrl()),
                        scope.personalScope(), config.getQueryScopeDescription(), scope.businessScopes()));
            }
        }
        return sources;
    }

    /** 仅取 JDBC 路径中的库名，连接地址和参数保留在 Infra。 */
    private static String databaseName(String url) {
        Matcher path = MYSQL_DATABASE.matcher(url);
        if (!path.matches()) {
            return null;
        }
        String name = path.group(1);
        try {
            return UriUtils.decode(name, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException ex) {
            // 某些已有连接直接使用百分号作为库名的一部分。
            return name;
        }
    }

    public String query(SupportChatQueryReqVO reqVO, LoginUser user) {
        // 每次执行均重新读取配置，停用或收窄范围后立即生效。
        DataSourceConfigDO config = dataSourceConfigService.getDataSourceConfig(reqVO.getDataSourceId());
        if (config == null || config.getId() <= DataSourceConfigDO.ID_MASTER
                || config.getUrl() == null || !config.getUrl().startsWith("jdbc:mysql:")) {
            throw exception(FORBIDDEN);
        }
        SupportChatScope scope = SupportChatScope.resolve(config.getSupportChatScopeText());
        Long tenantId = TenantUtils.isTenantEnable() ? user.getTenantId() : null;
        if ("my_business_records".equals(reqVO.getTool())) {
            String businessScope = reqVO.getBusinessScope();
            if (businessScope == null || !scope.businessScopes().contains(businessScope)) {
                throw exception(FORBIDDEN);
            }
            String operation = reqVO.getOperation();
            if (!"list".equals(operation) && !"count".equals(operation) && !"overview".equals(operation)) {
                throw invalidParamException("业务查询操作仅支持 list、count 或 overview");
            }
            return queryRepository.queryBusiness(config, businessScope, operation, reqVO.getExpectedTable(),
                    user.getId(), tenantId);
        }
        Tool tool = Tool.fromName(reqVO.getTool());
        if ((scope.personalScope() & tool.getScope()) == 0) {
            throw exception(FORBIDDEN);
        }
        return queryRepository.query(config, tool, user.getId(), user.getUserType(), tenantId);
    }

}
