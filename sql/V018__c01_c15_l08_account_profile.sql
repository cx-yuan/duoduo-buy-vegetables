-- ============================================================
-- V018：C01 消费者登录注册 / C15 消费者个人中心 / L08 社区团长个人中心
-- 目标库：ddmc
-- 说明：
--   1. C01 手机号自动注册并发安全：为 user_sensitive_info 增加仅针对「未删除且非空手机号」的唯一约束，
--      与代码中的独立事务（REQUIRES_NEW）+ 唯一键冲突回读逻辑配合，防止并发注册产生重复账号、
--      孤立用户记录及重复敏感信息记录；不自动删除/合并任何历史用户数据。
--   2. C15 复用 user（nickname/avatar/bio）、user_sensitive_info（phone），不新增表/字段；
--      头像文件存储目录由 jsj.file.avatar-dir（环境变量 AVATAR_DIR）配置，默认 D:/jsj/uploadPath/avatar，
--      与 jsj-admin 的 ruoyi.profile + /avatar（/profile/avatar/** 静态资源映射）保持一致。
--   3. L08 复用 sys_user / sys_profile 现有能力与 community_leader 角色，不新增表/字段/菜单。
--   4. 本脚本可重复执行（唯一索引已存在则跳过）；执行前请先手动运行下方「执行前检查」只读语句，
--      如发现重复数据，请人工核对业务后处理，脚本不会自动删除或合并数据。
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 0. 执行前检查（只读查询，不修改数据；请人工执行确认结果）
-- ------------------------------------------------------------

-- 0.1 检查未删除记录中重复的手机号（有结果需人工核对处理后再加唯一索引）
-- SELECT phone,
--        COUNT(1) AS duplicate_count,
--        GROUP_CONCAT(id ORDER BY id) AS sensitive_ids,
--        GROUP_CONCAT(user_id ORDER BY id) AS user_ids
-- FROM user_sensitive_info
-- WHERE is_delete = 0
--   AND phone IS NOT NULL
--   AND phone <> ''
-- GROUP BY phone
-- HAVING COUNT(1) > 1;

-- 0.2 检查同一手机号是否已关联多个不同用户（未删除记录）
-- SELECT phone, COUNT(DISTINCT user_id) AS user_count, GROUP_CONCAT(DISTINCT user_id ORDER BY user_id) AS user_ids
-- FROM user_sensitive_info
-- WHERE is_delete = 0
--   AND phone IS NOT NULL
--   AND phone <> ''
-- GROUP BY phone
-- HAVING COUNT(DISTINCT user_id) > 1;

-- 0.3 检查历史（含已删除）重复手机号，便于人工评估软删除记录影响（函数唯一索引不约束已删除记录）
-- SELECT phone, COUNT(1) AS total_count,
--        SUM(CASE WHEN is_delete = 0 THEN 1 ELSE 0 END) AS active_count
-- FROM user_sensitive_info
-- WHERE phone IS NOT NULL
--   AND phone <> ''
-- GROUP BY phone
-- HAVING total_count > 1;

-- 0.4 检查孤立敏感信息记录（关联用户不存在或已删除）
-- SELECT s.id AS sensitive_id, s.user_id, s.phone, s.open_id, s.is_delete, s.create_time
-- FROM user_sensitive_info s
-- LEFT JOIN `user` u ON u.id = s.user_id AND u.is_delete = 0
-- WHERE s.is_delete = 0
--   AND u.id IS NULL;

-- 0.5 检查孤立用户记录（无任何未删除敏感信息且非后台来源的消费者用户，供人工核对）
-- SELECT u.id, u.nickname, u.source_type, u.status, u.register_time
-- FROM `user` u
-- LEFT JOIN user_sensitive_info s ON s.user_id = u.id AND s.is_delete = 0
-- WHERE u.is_delete = 0
--   AND s.id IS NULL
--   AND u.source_type IN (2, 3);

-- ------------------------------------------------------------
-- 1. 手机号唯一约束（仅约束未删除且非空手机号；已删除历史记录不占用唯一性）
--    依赖 MySQL 8.0.13+ 函数索引；幂等：已存在则跳过
-- ------------------------------------------------------------
SET @uk_user_sensitive_phone_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'user_sensitive_info'
      AND index_name = 'uk_user_sensitive_phone_active'
);
SET @ddl := IF(@uk_user_sensitive_phone_exists = 0,
    'ALTER TABLE `user_sensitive_info` ADD UNIQUE KEY `uk_user_sensitive_phone_active` ((CASE WHEN `is_delete` = 0 AND `phone` IS NOT NULL AND `phone` <> '''' THEN `phone` ELSE NULL END))',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 2. 执行后核对（可手动执行）
-- ------------------------------------------------------------
-- SHOW INDEX FROM user_sensitive_info WHERE Key_name = 'uk_user_sensitive_phone_active';
-- SHOW CREATE TABLE user_sensitive_info;
--
-- 备注：若数据库版本低于 MySQL 8.0.13 不支持函数索引，
-- 请在确认 0.1/0.2 无重复数据后，人工评估已删除记录占用情况，
-- 再改为普通唯一索引：ALTER TABLE `user_sensitive_info` ADD UNIQUE KEY `uk_user_sensitive_phone` (`phone`);
