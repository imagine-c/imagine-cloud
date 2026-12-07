package com.coder.imagine.module.infra.dal.dataobject.db;

import com.coder.imagine.framework.mybatis.core.dataobject.BaseDO;
import com.coder.imagine.framework.mybatis.core.type.EncryptTypeHandler;
import com.coder.imagine.framework.tenant.core.aop.TenantIgnore;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 数据源配置
 *
 * @author imagine源码
 */
@TableName(value = "infra_data_source_config", autoResultMap = true)
@KeySequence("infra_data_source_config_seq") // 用于 Oracle、PostgreSQL、Kingbase、DB2、H2 数据库的主键自增。如果是 MySQL 等数据库，可不写。
@Data
@TenantIgnore
public class DataSourceConfigDO extends BaseDO {

    /**
     * 主键编号 - Master 数据源
     */
    public static final Long ID_MASTER = 0L;

    /**
     * 主键编号
     */
    private Long id;
    /**
     * 连接名
     */
    private String name;

    /** 管理员授权的客服查询项；未填写或空字符串表示关闭。 */
    @TableField(updateStrategy = FieldStrategy.NOT_NULL)
    private String supportChatScopeText;

    /** 数据源涵盖的业务范围，用于按问题匹配连接。更新时省略则保留，传空字符串则清空。 */
    @TableField(updateStrategy = FieldStrategy.NOT_NULL)
    private String queryScopeDescription;

    /**
     * 数据源连接
     */
    private String url;
    /**
     * 用户名
     */
    private String username;
    /**
     * 密码
     */
    @TableField(typeHandler = EncryptTypeHandler.class)
    private String password;

}
