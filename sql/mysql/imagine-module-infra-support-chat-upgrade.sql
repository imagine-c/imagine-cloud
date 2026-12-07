-- 在已有的基础设施库执行，可重复运行。新增字段不改变已有数据源的客服权限。
SET @support_chat_scope_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'infra_data_source_config' AND COLUMN_NAME = 'support_chat_scope'
), 'DO 0', 'ALTER TABLE `infra_data_source_config` ADD COLUMN `support_chat_scope` tinyint NOT NULL DEFAULT 0 COMMENT ''客服查询范围 (0 关闭，1 本人资料，2 本人站内信，3 两者)'' AFTER `name`');

PREPARE support_chat_scope_ddl FROM @support_chat_scope_ddl;
EXECUTE support_chat_scope_ddl;
DEALLOCATE PREPARE support_chat_scope_ddl;

-- 业务范围说明用于选库，留空时仍可按数据源名称选择。
SET @query_scope_description_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'infra_data_source_config' AND COLUMN_NAME = 'query_scope_description'
), 'DO 0', 'ALTER TABLE `infra_data_source_config` ADD COLUMN `query_scope_description` varchar(500) DEFAULT NULL COMMENT ''业务范围说明，供客服按提问匹配数据源'' AFTER `support_chat_scope`');

PREPARE query_scope_description_ddl FROM @query_scope_description_ddl;
EXECUTE query_scope_description_ddl;
DEALLOCATE PREPARE query_scope_description_ddl;
