package com.coder.imagine.module.infra.dal.mysql.db;

import cn.hutool.core.util.StrUtil;
import com.coder.imagine.framework.common.util.json.JsonUtils;
import com.coder.imagine.module.infra.dal.dataobject.db.DataSourceConfigDO;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.stereotype.Repository;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.exception;
import static com.coder.imagine.framework.common.exception.util.ServiceExceptionUtil.invalidParamException;
import static com.coder.imagine.module.infra.enums.ErrorCodeConstants.SUPPORT_CHAT_QUERY_FAILED;

/** 在已选的 MySQL 连接执行客服开放的只读查询，用户和租户始终由登录上下文提供。 */
@Repository
@Slf4j
public class SupportChatQueryRepository {

    private static final List<String> BUSINESS_FIELDS = List.of("id", "no", "order_no", "biz_no", "name", "title",
            "status", "product_id", "warehouse_id", "count", "quantity", "total_count", "stock_count",
            "price", "total_price", "amount", "order_time", "create_time");

    /** MCP 工具名与管理员开放查询范围的对应关系。 */
    public enum Tool {
        PROFILE("my_profile", 1),
        NOTIFICATIONS("my_notifications", 2),
        UNREAD_COUNT("my_unread_notification_count", 2);

        private final String name;
        @Getter
        private final int scope;

        Tool(String name, int scope) {
            this.name = name;
            this.scope = scope;
        }

        public static Tool fromName(String name) {
            for (Tool tool : values()) {
                if (tool.name.equals(name)) {
                    return tool;
                }
            }
            throw invalidParamException("未知的客服查询工具");
        }
    }

    public String query(DataSourceConfigDO config, Tool tool, Long userId, Integer userType, Long tenantId) {
        return withReadOnlyConnection(config, tool.name(), jdbc -> {
            switch (tool) {
                case PROFILE:
                    List<Map<String, Object>> users = jdbc.queryForList(
                            "SELECT u.username AS username, u.nickname AS nickname, d.name AS department " +
                            "FROM system_users u LEFT JOIN system_dept d ON d.id = u.dept_id " +
                            "AND d.deleted = 0 AND d.tenant_id = u.tenant_id " +
                            "WHERE u.id = ? AND u.deleted = 0 AND (? IS NULL OR u.tenant_id = ?)",
                            userId, tenantId, tenantId);
                    return JsonUtils.toJsonString(users.stream().findFirst().orElse(null));
                case NOTIFICATIONS:
                    List<Map<String, Object>> messages = jdbc.queryForList(
                            "SELECT template_nickname AS sender, template_content AS content, " +
                            "CASE WHEN read_status = 1 THEN '已读' ELSE '未读' END AS readStatus, " +
                            "CAST(create_time AS CHAR) AS sentAt FROM system_notify_message " +
                            "WHERE user_id = ? AND user_type = ? AND deleted = 0 AND (? IS NULL OR tenant_id = ?) " +
                            "ORDER BY id DESC LIMIT 10", userId, userType, tenantId, tenantId);
                    for (Map<String, Object> message : messages) {
                        String text = Jsoup.parseBodyFragment((String) message.get("content")).text();
                        message.put("content", StrUtil.maxLength(text, 300));
                    }
                    return JsonUtils.toJsonString(messages);
                case UNREAD_COUNT:
                    Long count = jdbc.queryForObject("SELECT COUNT(*) FROM system_notify_message " +
                            "WHERE user_id = ? AND user_type = ? AND deleted = 0 AND read_status = 0 " +
                            "AND (? IS NULL OR tenant_id = ?)", Long.class, userId, userType, tenantId, tenantId);
                    return JsonUtils.toJsonString(Collections.singletonMap("unreadCount", count));
                default:
                    throw new IllegalArgumentException("未知的客服查询工具");
            }
        });
    }

    /**
     * 在管理员授权的业务表中，只读取当前后台账号创建的记录。
     * 范围用于匹配元数据，SQL 标识符只能来自所选库的表和允许展示的列。
     */
    public String queryBusiness(DataSourceConfigDO config, String businessScope, String operation, String expectedTable,
                                Long userId, Long tenantId) {
        return withReadOnlyConnection(config, "my_business_records", jdbc -> {
            // 先解析唯一的表。重名时由管理员填写准确的表名，避免猜测。
            List<String> matches = findBusinessTables(jdbc, businessScope);
            if (matches.size() != 1) {
                String reason = matches.isEmpty() ? "未找到与此范围匹配的业务表" : "有多个业务表与此范围匹配";
                return JsonUtils.toJsonString(Map.of("message", reason + "，请管理员在客服查询范围中填写准确表名。"));
            }
            String table = matches.get(0);
            // 用户明确指定的表名只用于核对，不能决定候选表或消除授权范围的歧义。
            if (expectedTable != null && !table.equalsIgnoreCase(expectedTable)) {
                return JsonUtils.toJsonString(Map.of("message", "指定的表与当前授权范围不匹配，请选择对应的授权范围，或请管理员核对客服查询范围。"));
            }
            Set<String> columns = new HashSet<>(jdbc.queryForList(
                    "SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                    String.class, table));
            if (!columns.contains("creator") || (tenantId != null && !columns.contains("tenant_id"))) {
                return JsonUtils.toJsonString(Map.of("message", "该表缺少用于限定当前用户或租户的字段，无法查询。"));
            }

            // creator 通常是字符串，用字符串参数比较，避免数据库把非数字创建人转换成账号编号。
            String from = " FROM `" + table.replace("`", "``") + "` WHERE creator = ?";
            List<Object> args = new ArrayList<>();
            args.add(userId.toString());
            if (columns.contains("deleted")) {
                from += " AND deleted = 0";
            }
            if (tenantId != null) {
                from += " AND tenant_id = ?";
                args.add(tenantId);
            }
            // 概览和独立统计复用同一张授权表、同一组行过滤条件。
            boolean overview = "overview".equals(operation);
            Long count = null;
            if (overview || "count".equals(operation)) {
                count = jdbc.queryForObject("SELECT COUNT(*)" + from, Long.class, args.toArray());
                if (!overview) {
                    return JsonUtils.toJsonString(Map.of("count", count));
                }
            }

            // 仅投影常用业务摘要列，连接凭据、附件和长文本等字段不进入模型上下文。
            List<String> fields = BUSINESS_FIELDS.stream().filter(columns::contains).toList();
            List<String> order = List.of("create_time", "id").stream().filter(columns::contains)
                    .map(column -> "`" + column + "` DESC").toList();
            if (order.isEmpty()) {
                String message = fields.isEmpty() ? "该业务表没有可展示的摘要字段。"
                        : "该业务表没有创建时间或编号，无法列出最近记录。";
                return JsonUtils.toJsonString(overview ? Map.of("count", count, "records", List.of(), "message", message)
                        : Map.of("message", message));
            }
            String projection = fields.stream().map(column -> "`" + column + "`").collect(Collectors.joining(", "));
            String sql = "SELECT " + projection + from + " ORDER BY " + String.join(", ", order) + " LIMIT 10";
            List<Map<String, Object>> records = jdbc.queryForList(sql, args.toArray());
            return JsonUtils.toJsonString(overview ? Map.of("count", count, "records", records) : records);
        });
    }

    /** 物理表名优先。保留原有的注释匹配顺序，业务别名与已匹配的其他表冲突时由调用方拒绝查询。 */
    private List<String> findBusinessTables(JdbcTemplate jdbc, String scope) {
        String label = scope.strip();
        // “客户信息”“客户表”使用相同的业务名称，物理表名与完整注释仍按登记原文匹配。
        String subject = StrUtil.removeSuffix(StrUtil.removeSuffix(label, "表").stripTrailing(), "信息").stripTrailing();
        if (subject.isEmpty()) {
            subject = label;
        }
        List<Map<String, Object>> metadata = jdbc.queryForList(
                "SELECT TABLE_NAME AS tableName, TABLE_COMMENT AS tableComment FROM information_schema.TABLES "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE' "
                        + "AND (TABLE_NAME = ? OR LOCATE(?, TABLE_COMMENT) > 0)", label, subject);
        List<String> tableNames = new ArrayList<>();
        List<String> exactComments = new ArrayList<>();
        List<String> suffixes = new ArrayList<>();
        List<String> aliases = new ArrayList<>();
        for (Map<String, Object> row : metadata) {
            String name = (String) row.get("tableName");
            if (name.equals(label)) {
                return List.of(name);
            }
            if (name.equalsIgnoreCase(label)) {
                tableNames.add(name);
                continue;
            }
            String comment = Objects.toString(row.get("tableComment"), "").strip();
            String businessName = comment.endsWith("表") ? comment.substring(0, comment.length() - 1).strip() : comment;
            if (comment.equalsIgnoreCase(label) || businessName.equalsIgnoreCase(label)) {
                exactComments.add(name);
                continue;
            }
            if (businessName.endsWith(label)) {
                suffixes.add(name);
                continue;
            }
            // 只去掉与物理表模块一致的注释前缀，例如 crm_customer 的“CRM 客户表”。
            String modulePrefix = StrUtil.subBefore(name, '_', false) + " ";
            String entity = businessName.regionMatches(true, 0, modulePrefix, 0, modulePrefix.length())
                    ? businessName.substring(modulePrefix.length()).strip() : businessName;
            entity = StrUtil.removeSuffix(entity, "信息").stripTrailing();
            if (entity.equalsIgnoreCase(subject) || ("会员".equals(subject) && "会员用户".equals(entity))) {
                aliases.add(name);
            }
        }
        if (!tableNames.isEmpty()) {
            return tableNames;
        }
        List<String> matches = exactComments.isEmpty() ? suffixes : exactComments;
        matches.addAll(aliases);
        return matches;
    }

    private String withReadOnlyConnection(DataSourceConfigDO config, String tool, Function<JdbcTemplate, String> query) {
        Properties properties = new Properties();
        properties.setProperty("user", config.getUsername());
        properties.setProperty("password", config.getPassword());
        properties.setProperty("connectTimeout", "2000");
        properties.setProperty("socketTimeout", "4000");
        // 每次只连接选中的数据源；查询完成即关闭，后续请求使用管理员最新的凭据。
        try (Connection connection = DriverManager.getConnection(config.getUrl(), properties)) {
            connection.setReadOnly(true);
            JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
            jdbc.setQueryTimeout(3);
            return query.apply(jdbc);
        } catch (SQLException | DataAccessException ex) {
            // 数据库异常可能带有连接信息，日志只记录数据源编号、工具和异常类型。
            log.warn("客服数据源 {} 的工具 {} 查询失败，异常类型 {}", config.getId(), tool, ex.getClass().getSimpleName());
            throw exception(SUPPORT_CHAT_QUERY_FAILED);
        }
    }

}
