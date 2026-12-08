-- V13：Agent 支持自定义 LLM 端点（模型名 + Base URL + 加密后的 API Key）
-- api_key 存 AES-GCM 密文（Base64），解密密钥来自环境变量 LOH_SECRET_KEY
USE `let_out_house`;

SET @has_url := (SELECT COUNT(*) FROM information_schema.columns
                 WHERE table_schema='let_out_house' AND table_name='agent_config' AND column_name='base_url');
SET @s1 := IF(@has_url = 0,
    'ALTER TABLE `agent_config` ADD COLUMN `base_url` VARCHAR(255) NULL COMMENT ''自定义 LLM Base URL，空则用全局配置'' AFTER `model_name`',
    'SELECT ''base_url 已存在'' AS r');
PREPARE a FROM @s1; EXECUTE a; DEALLOCATE PREPARE a;

SET @has_key := (SELECT COUNT(*) FROM information_schema.columns
                 WHERE table_schema='let_out_house' AND table_name='agent_config' AND column_name='api_key');
SET @s2 := IF(@has_key = 0,
    'ALTER TABLE `agent_config` ADD COLUMN `api_key` VARCHAR(512) NULL COMMENT ''AES-GCM 密文（Base64），空则用全局配置'' AFTER `base_url`',
    'SELECT ''api_key 已存在'' AS r');
PREPARE b FROM @s2; EXECUTE b; DEALLOCATE PREPARE b;
