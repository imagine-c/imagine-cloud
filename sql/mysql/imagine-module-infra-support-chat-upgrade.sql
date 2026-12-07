-- 在已有的基础设施库执行。升级期间请暂停旧版应用修改数据源配置。
SET NAMES utf8mb4;

-- 旧版文本列的注释可能仍指向整数授权。仅旧版定义需要调整注释，并沿用原列类型和字符集。
SET @scope_ddl = COALESCE((
    SELECT IF(COLUMN_COMMENT = '客服可查询的业务范围，空串关闭，NULL 沿用原授权'
              AND DATA_TYPE = 'varchar' AND IS_NULLABLE = 'YES' AND COLUMN_DEFAULT IS NULL AND EXTRA = '',
        CONCAT('ALTER TABLE `infra_data_source_config` MODIFY COLUMN `support_chat_scope_text` ',
               COLUMN_TYPE, ' CHARACTER SET ', CHARACTER_SET_NAME, ' COLLATE ', COLLATION_NAME,
               ' DEFAULT NULL COMMENT ''客服可查询的业务范围，留空关闭'''),
        'DO 0')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'infra_data_source_config' AND COLUMN_NAME = 'support_chat_scope_text'
), 'ALTER TABLE `infra_data_source_config` ADD COLUMN `support_chat_scope_text` varchar(500) DEFAULT NULL COMMENT ''客服可查询的业务范围，留空关闭'' AFTER `name`');

PREPARE scope_ddl FROM @scope_ddl;
EXECUTE scope_ddl;
DEALLOCATE PREPARE scope_ddl;

-- 业务说明独立于授权，已填写的内容保留原值。
SET @description_ddl = IF(EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'infra_data_source_config' AND COLUMN_NAME = 'query_scope_description'
), 'DO 0', 'ALTER TABLE `infra_data_source_config` ADD COLUMN `query_scope_description` varchar(500) DEFAULT NULL COMMENT ''业务范围说明，供客服按提问匹配数据源'' AFTER `support_chat_scope_text`');

PREPARE description_ddl FROM @description_ddl;
EXECUTE description_ddl;
DEALLOCATE PREPARE description_ddl;

SET @has_legacy_scope = EXISTS (
    SELECT 1 FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'infra_data_source_config' AND COLUMN_NAME = 'support_chat_scope'
);

-- 文本为 NULL 才需要迁移。管理员保存的空字符串表示关闭，自定义业务原文也应保留。
SET @scope_update = IF(@has_legacy_scope,
    'UPDATE `infra_data_source_config`
     SET `support_chat_scope_text` = CASE `support_chat_scope`
         WHEN 1 THEN ''本人资料'' WHEN 2 THEN ''本人站内信'' WHEN 3 THEN ''本人资料和站内信'' ELSE '''' END,
         `update_time` = `update_time`
     WHERE `support_chat_scope_text` IS NULL',
    'UPDATE `infra_data_source_config` SET `support_chat_scope_text` = '''', `update_time` = `update_time` WHERE `support_chat_scope_text` IS NULL');

PREPARE scope_update FROM @scope_update;
EXECUTE scope_update;
DEALLOCATE PREPARE scope_update;

-- 客户端若在某一步骤报错后继续执行，仍有未迁移数据时保留旧列，以便修复后重试。
SET @scope_drop = IF(@has_legacy_scope AND NOT EXISTS (
    SELECT 1 FROM `infra_data_source_config` WHERE `support_chat_scope_text` IS NULL
), 'ALTER TABLE `infra_data_source_config` DROP COLUMN `support_chat_scope`', 'DO 0');

PREPARE scope_drop FROM @scope_drop;
EXECUTE scope_drop;
DEALLOCATE PREPARE scope_drop;
