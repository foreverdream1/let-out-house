-- =====================================================================
-- let-out-house  V9：knowledge_base 集合名唯一键纳入 deleted
--
-- 问题：原 uk_collection_name(collection_name) 是单列全局唯一，
--      逻辑删除后旧行仍占用 collection_name，导致同 kb_code 重建知识库时
--      必然撞 uk_collection_name（软删行不会被物理删除）。
--
-- 修复：改为 uk_collection_name_deleted(collection_name, deleted)，
--      与项目既有约定一致（唯一键带 deleted，删除时写自身 id）。
--      跨租户隔离仍由 collection_name 生成规则保证：
--      collection_name = kb_{tenantId}_{kbCode}
--
-- 执行账号：loh_migrate
-- 幂等：可重复执行
-- =====================================================================

USE `let_out_house`;

SET @has_old := (SELECT COUNT(*) FROM information_schema.statistics
                 WHERE table_schema = 'let_out_house'
                   AND table_name = 'knowledge_base'
                   AND index_name = 'uk_collection_name');

SET @sql := IF(@has_old > 0,
    'ALTER TABLE `knowledge_base` DROP INDEX `uk_collection_name`',
    'SELECT ''uk_collection_name 已不存在，跳过删除'' AS result');
PREPARE s1 FROM @sql; EXECUTE s1; DEALLOCATE PREPARE s1;

SET @has_new := (SELECT COUNT(*) FROM information_schema.statistics
                 WHERE table_schema = 'let_out_house'
                   AND table_name = 'knowledge_base'
                   AND index_name = 'uk_collection_name_deleted');

SET @sql2 := IF(@has_new = 0,
    'ALTER TABLE `knowledge_base` ADD UNIQUE KEY `uk_collection_name_deleted` (`collection_name`, `deleted`)',
    'SELECT ''uk_collection_name_deleted 已存在，跳过创建'' AS result');
PREPARE s2 FROM @sql2; EXECUTE s2; DEALLOCATE PREPARE s2;
