-- =====================================================================
-- let-out-house  V11：message 增加引用校验提示
--
-- 背景：P2-5 引用校验（幻觉检测）。模型可能在回答里编造 [3]，而 cites
--       只有 [1][2]。校验结果单独落一列，而不是塞进 citations 的 JSON：
--       citations 是「数组」结构，已被前端契约（§7）依赖，改成包装对象
--       会破坏兼容性。
--
-- 执行账号：loh_migrate
-- 幂等：可重复执行
-- =====================================================================

USE `let_out_house`;

SET @has_col := (SELECT COUNT(*) FROM information_schema.columns
                 WHERE table_schema = 'let_out_house'
                   AND table_name = 'message'
                   AND column_name = 'citation_warning');

SET @sql := IF(@has_col = 0,
    'ALTER TABLE `message` ADD COLUMN `citation_warning` VARCHAR(255) NULL COMMENT ''引用校验提示（无效引用/未引用知识库）'' AFTER `citations`',
    'SELECT ''citation_warning 已存在，跳过'' AS result');
PREPARE s FROM @sql; EXECUTE s; DEALLOCATE PREPARE s;
