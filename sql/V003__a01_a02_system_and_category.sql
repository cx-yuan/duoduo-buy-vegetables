-- ============================================================
-- V003：A01 系统管理（角色 / 菜单 / 字典 / 演示账号） + A02 商品分类管理权限
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据、调整演示菜单可见性，不删除、不清空现有数据
--   2. 执行后请在「系统管理 → 字典管理」点击「刷新缓存」（或重启 jsj-admin）使新增字典生效
--   3. 菜单权限标识：dd:category:list / query / add / edit / remove
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 角色：平台管理员、社区团长
-- ------------------------------------------------------------
INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
SELECT '平台管理员', 'platform_admin', 3, '1', 1, 1, '0', '0', 'admin', sysdate(), '平台管理员：完整业务管理权限'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'platform_admin' AND del_flag = '0');

INSERT INTO sys_role (role_name, role_key, role_sort, data_scope, menu_check_strictly, dept_check_strictly, status, del_flag, create_by, create_time, remark)
SELECT '社区团长', 'community_leader', 4, '1', 1, 1, '0', '0', 'admin', sysdate(), '社区团长：仅可访问团长业务菜单，不可访问平台管理功能'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_role WHERE role_key = 'community_leader' AND del_flag = '0');

-- ------------------------------------------------------------
-- 2. 菜单：商品管理目录 + 商品分类管理 + 按钮权限
-- ------------------------------------------------------------
-- 2000 商品管理（目录）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2000, '商品管理', 0, 4, 'dd', NULL, '', 'Dd', 1, 0, 'M', '0', '0', '', 'shopping', 'admin', sysdate(), '商品管理目录'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2000);

-- 2001 商品分类（菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2001, '商品分类', 2000, 1, 'category', 'dd/category/index', '', 'DdCategory', 1, 0, 'C', '0', '0', 'dd:category:list', 'tree', 'admin', sysdate(), '商品分类管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2001);

-- 2002 分类查询（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2002, '分类查询', 2001, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:category:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2002);

-- 2003 分类新增（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2003, '分类新增', 2001, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:category:add', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2003);

-- 2004 分类修改（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2004, '分类修改', 2001, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:category:edit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2004);

-- 2005 分类删除（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2005, '分类删除', 2001, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:category:remove', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2005);

-- ------------------------------------------------------------
-- 3. 角色菜单权限
--    平台管理员：授予全部菜单（含新增的商品分类菜单与按钮）
--    社区团长：本次不授予任何平台菜单，后续团长业务菜单（L01 起）按需追加
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 4. 演示账号（默认密码均为 admin123，上线前请修改）
--    platform_admin   → 平台管理员
--    community_leader → 社区团长
-- ------------------------------------------------------------
INSERT INTO sys_user (dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, create_by, create_time, remark)
SELECT 103, 'platform_admin', '平台管理员', '00', '', '', '0', '', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', 'admin', sysdate(), '演示账号：平台管理员（默认密码 admin123）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'platform_admin' AND del_flag = '0');

INSERT INTO sys_user (dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, create_by, create_time, remark)
SELECT 103, 'community_leader', '社区团长', '00', '', '', '0', '', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', 'admin', sysdate(), '演示账号：社区团长（默认密码 admin123）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'community_leader' AND del_flag = '0');

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM sys_user u
CROSS JOIN sys_role r
WHERE u.user_name = 'platform_admin'
  AND u.del_flag = '0'
  AND r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);

INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM sys_user u
CROSS JOIN sys_role r
WHERE u.user_name = 'community_leader'
  AND u.del_flag = '0'
  AND r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);

-- ------------------------------------------------------------
-- 5. 字典：业务通用状态（0停用 1启用），供商品分类等 dd 业务页面使用
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '业务通用状态', 'dd_common_status', '0', 'admin', sysdate(), 'dd 业务表通用状态：0停用 1启用'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_common_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '启用', '1', 'dd_common_status', '', 'success', 'Y', '0', 'admin', sysdate(), '启用状态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_common_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '停用', '0', 'dd_common_status', '', 'info', 'N', '0', 'admin', sysdate(), '停用状态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_common_status' AND dict_value = '0');

-- ------------------------------------------------------------
-- 6. 隐藏与业务无关的演示菜单（仅调整可见性，不删除菜单及权限数据）
--    4 若依官网、115 表单构建、117 系统接口
-- ------------------------------------------------------------
UPDATE sys_menu SET visible = '1' WHERE menu_id IN (4, 115, 117) AND visible = '0';

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT role_id, role_name, role_key FROM sys_role WHERE role_key IN ('platform_admin', 'community_leader');
-- SELECT menu_id, menu_name, parent_id, menu_type, perms, visible FROM sys_menu WHERE menu_id BETWEEN 2000 AND 2005 OR menu_id IN (4, 115, 117);
-- SELECT r.role_key, COUNT(1) AS menu_count FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id GROUP BY r.role_key;
-- ------------------------------------------------------------
