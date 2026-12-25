-- ============================================================
-- V009：A09 团长入驻审核 + C14 消费者团长入驻（菜单 / 按钮权限 / 字典）
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 复用已有 dd_leader_application 业务表（V002 已建），不新增表、不新增外键/CHECK
--   3. 在「用户管理(2100)」下新增 2114 团长入驻审核 菜单及按钮：
--        dd:leaderApplication:list  / query / audit
--   4. 仅平台管理员（platform_admin）授予菜单与按钮，社区团长无入驻审核权限
--   5. 新增字典 dd_leader_audit_status：0待审核 1已通过 2已拒绝（对应 dd_leader_application.audit_status）
--   6. 执行后请在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增字典与菜单权限生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 菜单与按钮权限（挂载于 2100 用户管理目录下，避免菜单ID冲突）
-- ------------------------------------------------------------
-- 2114 团长入驻审核（菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2114, '团长入驻审核', 2100, 4, 'leaderApplication', 'dd/leaderApplication/index', '', 'DdLeaderApplication', 1, 0, 'C', '0', '0', 'dd:leaderApplication:list', 'form', 'admin', sysdate(), '团长入驻审核菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2114);

-- 2115 申请详情（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2115, '申请详情', 2114, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderApplication:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2115);

-- 2116 入驻审核（按钮：审核通过 / 审核拒绝）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2116, '入驻审核', 2114, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderApplication:audit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2116);

-- ------------------------------------------------------------
-- 2. 角色菜单授权：仅平台管理员
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2114, 2115, 2116)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 字典：团长入驻审核状态（对应 dd_leader_application.audit_status）
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '团长入驻审核状态', 'dd_leader_audit_status', '0', 'admin', sysdate(), '团长入驻申请审核状态：0待审核 1已通过 2已拒绝'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_leader_audit_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '待审核', '0', 'dd_leader_audit_status', '', 'warning', 'Y', '0', 'admin', sysdate(), '待审核'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_leader_audit_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '已通过', '1', 'dd_leader_audit_status', '', 'success', 'N', '0', 'admin', sysdate(), '审核通过'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_leader_audit_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '已拒绝', '2', 'dd_leader_audit_status', '', 'danger', 'N', '0', 'admin', sysdate(), '审核拒绝'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_leader_audit_status' AND dict_value = '2');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2114, 2115, 2116);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2114, 2115, 2116);
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type = 'dd_leader_audit_status' ORDER BY dict_sort;
-- SELECT id, user_id, applicant_name, point_name, audit_status, audit_time, leader_id, pickup_point_id FROM dd_leader_application ORDER BY create_time DESC LIMIT 20;
-- ------------------------------------------------------------
