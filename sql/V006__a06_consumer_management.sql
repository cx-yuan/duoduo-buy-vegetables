-- ============================================================
-- V006：A06 消费者管理（菜单 / 按钮权限 / 字典）
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 新增一级业务目录 2100 用户管理，其下 2101 消费者管理；复用移动端 user / user_sensitive_info /
--      user_login_session 表，不新增消费者表
--   3. 权限标识：dd:consumer:list / dd:consumer:query / dd:consumer:status
--   4. 仅平台管理员（platform_admin）授予相关菜单与按钮，社区团长无消费者管理权限
--   5. 执行后请在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增字典生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 菜单：2100 用户管理（一级目录）
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2100, '用户管理', 0, 5, 'consumer', NULL, '', 'Consumer', 1, 0, 'M', '0', '0', '', 'peoples', 'admin', sysdate(), '用户管理目录'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2100);

-- 2101 消费者管理（菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2101, '消费者管理', 2100, 1, 'list', 'dd/consumer/index', '', 'DdConsumer', 1, 0, 'C', '0', '0', 'dd:consumer:list', 'user', 'admin', sysdate(), '消费者管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2101);

-- 2102 消费者详情（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2102, '消费者详情', 2101, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:consumer:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2102);

-- 2103 账号启停（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2103, '账号启停', 2101, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:consumer:status', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2103);

-- ------------------------------------------------------------
-- 2. 角色菜单权限：仅平台管理员授予用户管理/消费者管理及按钮
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2100, 2101, 2102, 2103)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 字典：消费者注册来源（对应 user.source_type）
--    1后台创建 2手机号注册 3微信小程序 4微信公众号 5邮箱注册
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '消费者注册来源', 'dd_user_source_type', '0', 'admin', sysdate(), '消费者注册来源：1后台创建 2手机号注册 3微信小程序 4微信公众号 5邮箱注册'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_user_source_type');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '后台创建', '1', 'dd_user_source_type', '', 'info', 'N', '0', 'admin', sysdate(), '后台创建'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_user_source_type' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '手机号注册', '2', 'dd_user_source_type', '', 'success', 'N', '0', 'admin', sysdate(), '手机号注册'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_user_source_type' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '微信小程序', '3', 'dd_user_source_type', '', 'primary', 'N', '0', 'admin', sysdate(), '微信小程序'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_user_source_type' AND dict_value = '3');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 4, '微信公众号', '4', 'dd_user_source_type', '', 'primary', 'N', '0', 'admin', sysdate(), '微信公众号'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_user_source_type' AND dict_value = '4');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 5, '邮箱注册', '5', 'dd_user_source_type', '', 'info', 'N', '0', 'admin', sysdate(), '邮箱注册'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_user_source_type' AND dict_value = '5');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id BETWEEN 2100 AND 2103;
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id BETWEEN 2100 AND 2103;
-- SELECT dict_type, dict_value, dict_label FROM sys_dict_data WHERE dict_type = 'dd_user_source_type';
-- ------------------------------------------------------------
