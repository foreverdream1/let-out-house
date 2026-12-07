-- =====================================================================
-- let-out-house  V10：租户配额配置
--
-- 设计：
--   1. 配额是运营配置（可审计、可修改），放 DB；
--      当日用量是高频计数，放 Redis（见 QuotaGuard）。
--   2. daily_token_quota / hourly_upload_limit / daily_upload_limit
--      为 0 表示「不限」，这是配额类功能的安全默认值。
--   3. 没有 deleted 列：配额是「每租户一行」的配置，停用用 status=0。
--   4. 有 tenant_id 列 → 业务查询由拦截器自动隔离；
--      跨租户聚合（定时纠偏）必须 @InterceptorIgnore(tenantLine="true")。
--
-- 执行账号：loh_migrate
-- 幂等：可重复执行
-- =====================================================================

USE `let_out_house`;

CREATE TABLE IF NOT EXISTS `tenant_quota`
(
    `id`                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    `tenant_id`           BIGINT UNSIGNED NOT NULL COMMENT '租户ID',
    `daily_token_quota`   BIGINT          NOT NULL DEFAULT 0 COMMENT '每日token上限，0=不限',
    `hourly_upload_limit` INT             NOT NULL DEFAULT 0 COMMENT '每小时上传文档数上限，0=不限',
    `daily_upload_limit`  INT             NOT NULL DEFAULT 0 COMMENT '每日上传文档数上限，0=不限',
    `single_file_max_mb`  INT             NOT NULL DEFAULT 20 COMMENT '单文件大小上限(MB)',
    `status`              TINYINT         NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    `created_at`          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    `updated_at`          DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci COMMENT ='租户配额配置';

-- 现有租户初始化：默认宽松，避免打断已有演示
INSERT INTO `tenant_quota` (`tenant_id`, `daily_token_quota`, `hourly_upload_limit`, `daily_upload_limit`, `single_file_max_mb`)
VALUES (1, 200000, 20, 100, 20)
ON DUPLICATE KEY UPDATE `updated_at` = CURRENT_TIMESTAMP(3);
