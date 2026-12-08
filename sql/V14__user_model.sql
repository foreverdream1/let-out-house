-- V14：用户私有模型（每人自建、互相不可见）
USE `let_out_house`;
CREATE TABLE IF NOT EXISTS `user_model` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `tenant_id` BIGINT UNSIGNED NOT NULL,
  `user_id` BIGINT UNSIGNED NOT NULL COMMENT '归属用户：他人不可见、不可用',
  `model_name` VARCHAR(128) NOT NULL COMMENT '模型标识，如 glm-4-flash / my-llama',
  `label` VARCHAR(128) NULL COMMENT '展示名',
  `base_url` VARCHAR(255) NOT NULL COMMENT 'OpenAI 兼容 Base URL',
  `api_key` VARCHAR(512) NOT NULL COMMENT 'AES-GCM 密文（Base64）',
  `status` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  `deleted` BIGINT UNSIGNED NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_model` (`tenant_id`, `user_id`, `model_name`, `deleted`),
  KEY `idx_user` (`tenant_id`, `user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户私有模型';
