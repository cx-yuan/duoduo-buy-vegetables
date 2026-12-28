-- ============================================================
-- V014：L05 团长提货核销 + C11 消费者提货管理 + A13 后台提货核销记录
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据/索引，不删除、不清空现有数据，不修改历史SQL
--   2. 复用现有业务表 dd_order / dd_order_item / dd_pickup_verify_log / dd_pickup_point / dd_leader /
--      dd_delivery_batch / dd_delivery_batch_order，不重复新建核销表；依赖已有唯一索引：
--        uk_pickup_verify_order(order_id)   同一订单仅一条核销记录（并发/重复核销兜底）
--        uk_order_pickup_code(pickup_code)  提货码唯一
--   3. 平台管理员（platform_admin）：在 V010 的 2200 商城运营目录下新增：
--        menu_id 2250 提货核销记录   dd:pickupVerifyLog:list    （组件 dd/pickupVerifyLog/index）
--        menu_id 2251 核销详情       dd:pickupVerifyLog:query
--   4. 社区团长（community_leader）：在 V007 的 2120 团长中心目录下新增：
--        menu_id 2260 提货核销       dd:leaderVerify:list       （组件 dd/leaderVerify/index）
--        menu_id 2261 查询提货码     dd:leaderVerify:query
--        menu_id 2262 确认核销       dd:leaderVerify:verify
--   5. 新增索引 idx_pickup_verify_time(verify_time) 支撑后台按核销时间范围查询（可重复执行）
--   6. 状态字典/订单状态/支付状态复用 V011 的 dd_order_status / dd_pay_status，不新增字典
--   7. 执行顺序：需已执行 V007（2120 团长中心）与 V010（2200 商城运营）；
--      执行后在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增菜单权限生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 平台管理员菜单：商城运营(2200) -> 提货核销记录(2250) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2250, '提货核销记录', 2200, 4, 'pickupVerify', 'dd/pickupVerifyLog/index', '', 'DdPickupVerifyLog', 1, 0, 'C', '0', '0', 'dd:pickupVerifyLog:list', 'log', 'admin', sysdate(), '后台提货核销记录菜单（只读）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2250);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2251, '核销详情', 2250, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:pickupVerifyLog:query', '#', 'admin', sysdate(), '提货核销记录详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2251);

-- ------------------------------------------------------------
-- 2. 社区团长菜单：团长中心(2120) -> 提货核销(2260) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2260, '提货核销', 2120, 4, 'verify', 'dd/leaderVerify/index', '', 'DdLeaderVerify', 1, 0, 'C', '0', '0', 'dd:leaderVerify:list', 'guide', 'admin', sysdate(), '团长端提货核销及核销记录菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2260);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2261, '查询提货码', 2260, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderVerify:query', '#', 'admin', sysdate(), '团长按提货码查询待核销订单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2261);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2262, '确认核销', 2260, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderVerify:verify', '#', 'admin', sysdate(), '团长确认提货核销'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2262);

-- ------------------------------------------------------------
-- 3. 角色菜单授权
--    平台管理员：提货核销记录及按钮
--    社区团长：提货核销及按钮
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2250, 2251)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND m.menu_id IN (2260, 2261, 2262)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 4. 核销记录按核销时间查询辅助索引（可重复执行）
-- ------------------------------------------------------------
SET @idx_pickup_verify_time_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_pickup_verify_log'
      AND index_name = 'idx_pickup_verify_time'
);
SET @ddl := IF(@idx_pickup_verify_time_exists = 0,
    'ALTER TABLE dd_pickup_verify_log ADD KEY idx_pickup_verify_time (verify_time)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2250, 2251, 2260, 2261, 2262);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2250, 2251, 2260, 2261, 2262) ORDER BY r.role_key, rm.menu_id;
-- SHOW INDEX FROM dd_pickup_verify_log WHERE Key_name IN ('uk_pickup_verify_order', 'idx_pickup_verify_point', 'idx_pickup_verify_time');
-- ------------------------------------------------------------
