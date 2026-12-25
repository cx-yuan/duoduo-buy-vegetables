-- ============================================================
-- V010：A16 轮播图管理 + A17 商城公告（菜单 / 按钮权限 / 字典）
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 复用已有 dd_banner 表与 sys_notice 表，不新增业务表
--   3. 新增一级目录 2200 商城运营，下挂 2201 轮播图管理 及按钮：
--        dd:banner:list / query / add / edit / status / remove
--   4. 仅平台管理员（platform_admin）授予轮播图管理菜单与按钮，社区团长无权限
--   5. 复用已有「通知公告」菜单（menu_id=107，权限 system:notice:*）发布/编辑/启停商城公告，不重复建菜单
--   6. 新增字典 dd_banner_jump_type（0不跳转 1商品详情 2商品分类）
--   7. sys_notice_type 字典新增类型值 3=商城公告（消费者端仅展示该类型且状态正常的公告）
--   8. 执行后请在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增字典与菜单权限生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 菜单与按钮权限（2200-2206，避免与现有菜单ID冲突）
-- ------------------------------------------------------------
-- 2200 商城运营（一级目录）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2200, '商城运营', 0, 7, 'mall', NULL, '', 'Mall', 1, 0, 'M', '0', '0', '', 'shopping', 'admin', sysdate(), '商城运营目录'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2200);

-- 2201 轮播图管理（菜单）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2201, '轮播图管理', 2200, 1, 'banner', 'dd/banner/index', '', 'DdBanner', 1, 0, 'C', '0', '0', 'dd:banner:list', 'guide', 'admin', sysdate(), '商城轮播图管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2201);

-- 2202 轮播图查询（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2202, '轮播图查询', 2201, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:banner:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2202);

-- 2203 轮播图新增（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2203, '轮播图新增', 2201, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:banner:add', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2203);

-- 2204 轮播图修改（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2204, '轮播图修改', 2201, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:banner:edit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2204);

-- 2205 轮播图启停（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2205, '轮播图启停', 2201, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:banner:status', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2205);

-- 2206 轮播图删除（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2206, '轮播图删除', 2201, 5, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:banner:remove', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2206);

-- ------------------------------------------------------------
-- 2. 角色菜单授权：仅平台管理员授予商城运营/轮播图管理及按钮
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2200, 2201, 2202, 2203, 2204, 2205, 2206)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 字典：轮播图跳转类型（0不跳转 1商品详情 2商品分类）
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '轮播图跳转类型', 'dd_banner_jump_type', '0', 'admin', sysdate(), '轮播图跳转类型：0不跳转 1商品详情 2商品分类'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_banner_jump_type');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '不跳转', '0', 'dd_banner_jump_type', '', 'info', 'Y', '0', 'admin', sysdate(), '不跳转'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_banner_jump_type' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '商品详情', '1', 'dd_banner_jump_type', '', 'success', 'N', '0', 'admin', sysdate(), '跳转商品详情'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_banner_jump_type' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '商品分类', '2', 'dd_banner_jump_type', '', 'warning', 'N', '0', 'admin', sysdate(), '跳转商品分类'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_banner_jump_type' AND dict_value = '2');

-- ------------------------------------------------------------
-- 4. 公告类型字典：新增 3=商城公告（消费者端仅展示该类型且状态正常的公告）
-- ------------------------------------------------------------
INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '商城公告', '3', 'sys_notice_type', '', 'primary', 'N', '0', 'admin', sysdate(), '商城公告：消费者端可见'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'sys_notice_type' AND dict_value = '3');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id BETWEEN 2200 AND 2206;
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id BETWEEN 2200 AND 2206;
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type IN ('dd_banner_jump_type', 'sys_notice_type') ORDER BY dict_type, dict_sort;
-- ------------------------------------------------------------
