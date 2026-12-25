-- ============================================================
-- V007：A07 团长管理 + A08 自提点管理 + L02 团长端自提点维护（菜单 / 按钮权限 / 角色授权）
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 平台管理员：用户管理(2100) 下新增 2104 团长管理、2105 自提点管理 及对应按钮
--   3. 社区团长：新增一级目录 2120 团长中心，下挂 2121 自提点管理（仅授权社区团长）
--   4. 状态字典复用已有 dd_common_status（0停用 1启用），不重复创建
--   5. 执行后请在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使菜单权限生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 平台管理员菜单
-- ------------------------------------------------------------
-- 2104 团长管理（菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2104, '团长管理', 2100, 2, 'leader', 'dd/leader/index', '', 'DdLeader', 1, 0, 'C', '0', '0', 'dd:leader:list', 'people', 'admin', sysdate(), '团长管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2104);

-- 2105 自提点管理（菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2105, '自提点管理', 2100, 3, 'pickup', 'dd/pickup/index', '', 'DdPickupPoint', 1, 0, 'C', '0', '0', 'dd:pickupPoint:list', 'tree', 'admin', sysdate(), '自提点管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2105);

-- 2106 团长查询（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2106, '团长查询', 2104, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leader:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2106);

-- 2107 团长新增（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2107, '团长新增', 2104, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leader:add', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2107);

-- 2108 团长修改（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2108, '团长修改', 2104, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leader:edit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2108);

-- 2109 团长启停（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2109, '团长启停', 2104, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leader:status', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2109);

-- 2110 自提点查询（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2110, '自提点查询', 2105, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:pickupPoint:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2110);

-- 2111 自提点新增（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2111, '自提点新增', 2105, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:pickupPoint:add', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2111);

-- 2112 自提点修改（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2112, '自提点修改', 2105, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:pickupPoint:edit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2112);

-- 2113 自提点启停（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2113, '自提点启停', 2105, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:pickupPoint:status', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2113);

-- ------------------------------------------------------------
-- 2. 社区团长菜单（仅授权社区团长）
-- ------------------------------------------------------------
-- 2120 团长中心（一级目录）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2120, '团长中心', 0, 6, 'leader-center', NULL, '', 'LeaderCenter', 1, 0, 'M', '0', '0', '', 'peoples', 'admin', sysdate(), '团长端业务目录'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2120);

-- 2121 自提点管理（团长端菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2121, '自提点管理', 2120, 1, 'pickup', 'dd/leaderPickup/index', '', 'DdLeaderPickup', 1, 0, 'C', '0', '0', 'dd:leaderPickup:list', 'tree', 'admin', sysdate(), '团长端自提点管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2121);

-- 2122 修改联系方式（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2122, '修改联系方式', 2121, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderPickup:edit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2122);

-- ------------------------------------------------------------
-- 3. 角色菜单授权
--    平台管理员：团长管理、自提点管理及按钮
--    社区团长：团长中心 / 自提点管理 / 修改联系方式
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2104, 2105, 2106, 2107, 2108, 2109, 2110, 2111, 2112, 2113)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND m.menu_id IN (2120, 2121, 2122)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id BETWEEN 2104 AND 2122;
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id BETWEEN 2104 AND 2122;
-- ------------------------------------------------------------
