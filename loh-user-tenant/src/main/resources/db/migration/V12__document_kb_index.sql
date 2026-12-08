-- =====================================================================
-- V12：document 表补 (tenant_id, kb_id, id) 索引
--
-- 背景：文档列表接口按 kb_id 过滤（租户由拦截器追加 tenant_id）后
--      按 id 倒序分页。现有 uk_tenant_kb_doc(tenant_id, kb_id, doc_name, deleted)
--      前两列可用，但排序需要 filesort。
--      该索引把排序也覆盖掉，kb 下文档多时列表查询更稳。
--
-- 这是 Flyway 接管后的第一条迁移（V1~V11 为历史手工脚本，见 sql/README.md）。
-- 幂等：先查 information_schema，已存在则跳过
-- =====================================================================

SET @has_idx := (SELECT COUNT(*) FROM information_schema.statistics
                 WHERE table_schema = DATABASE()
                   AND table_name = 'document'
                   AND index_name = 'idx_tenant_kb_id');

SET @sql := IF(@has_idx = 0,
    'ALTER TABLE `document` ADD INDEX `idx_tenant_kb_id` (`tenant_id`, `kb_id`, `id`)',
    'SELECT ''idx_tenant_kb_id 已存在，跳过'' AS result');
PREPARE s FROM @sql;
EXECUTE s;
DEALLOCATE PREPARE s;
