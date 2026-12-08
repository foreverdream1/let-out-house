-- V15：私有模型支持自定义单价（元/百万 token，与 model_price 口径一致）
USE `let_out_house`;
SET @c := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='let_out_house' AND table_name='user_model' AND column_name='input_price');
SET @s := IF(@c=0,'ALTER TABLE `user_model` ADD COLUMN `input_price` DECIMAL(10,6) NOT NULL DEFAULT 0 COMMENT ''输入单价 元/百万token'' AFTER `api_key`','SELECT 1'); PREPARE a FROM @s; EXECUTE a; DEALLOCATE PREPARE a;
SET @c2 := (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema='let_out_house' AND table_name='user_model' AND column_name='output_price');
SET @s2 := IF(@c2=0,'ALTER TABLE `user_model` ADD COLUMN `output_price` DECIMAL(10,6) NOT NULL DEFAULT 0 COMMENT ''输出单价 元/百万token'' AFTER `input_price`','SELECT 1'); PREPARE b FROM @s2; EXECUTE b; DEALLOCATE PREPARE b;
