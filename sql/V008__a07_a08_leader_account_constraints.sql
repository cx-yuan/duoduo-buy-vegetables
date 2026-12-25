-- ============================================================
-- V008：A07/A08 团长账号一致性约束修复
-- 目标库：ddmc
-- 说明：
--   1. 统一团长姓名与 sys_user.nick_name 的长度限制为 64（与 dd_leader.leader_name 一致）
--   2. 为 sys_user.user_name 增加唯一索引，防止并发创建重复登录账号
--   3. 脚本可重复执行；执行前请先检查是否存在重复登录账号（见文末核对语句）
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 用户昵称长度统一为 64（原为 30，与团长姓名长度不一致）
-- ------------------------------------------------------------
ALTER TABLE sys_user MODIFY COLUMN nick_name varchar(64) NOT NULL DEFAULT '' COMMENT '用户昵称';

-- ------------------------------------------------------------
-- 2. 登录账号唯一索引（幂等：已存在则跳过）
--    注意：若历史数据存在重复 user_name，需先清理后再执行
-- ------------------------------------------------------------
SET @uk_user_name_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'sys_user'
      AND index_name = 'uk_sys_user_user_name'
);
SET @ddl := IF(@uk_user_name_exists = 0,
    'ALTER TABLE sys_user ADD UNIQUE KEY uk_sys_user_user_name (user_name)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 执行前/后核对（可手动执行）：
-- 检查重复登录账号（有结果需先处理）：
-- SELECT user_name, COUNT(1) cnt FROM sys_user GROUP BY user_name HAVING cnt > 1;
-- 检查字段与索引：
-- SHOW COLUMNS FROM sys_user LIKE 'nick_name';
-- SHOW INDEX FROM sys_user WHERE Key_name = 'uk_sys_user_user_name';
-- ------------------------------------------------------------
