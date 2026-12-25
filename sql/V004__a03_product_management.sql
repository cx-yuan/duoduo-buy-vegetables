-- ============================================================
-- V004：A03 商品管理（菜单 / 按钮权限 / 字典）
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 沿用 V003 的菜单体系：2000 商品管理（目录）下新增 2006 商品管理（菜单）
--   3. 编辑页为前端隐藏动态路由（/dd/product-edit/index/:id?），不需要菜单记录
--   4. 执行后请在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增字典生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 菜单：2006 商品管理（菜单）
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2006, '商品管理', 2000, 2, 'product', 'dd/product/index', '', 'DdProduct', 1, 0, 'C', '0', '0', 'dd:product:list', 'list', 'admin', sysdate(), '商品管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2006);

-- 2008 商品查询（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2008, '商品查询', 2006, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:product:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2008);

-- 2009 商品新增（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2009, '商品新增', 2006, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:product:add', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2009);

-- 2010 商品修改（按钮，同时控制推荐/取消推荐）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2010, '商品修改', 2006, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:product:edit', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2010);

-- 2011 商品上下架（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2011, '商品上下架', 2006, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:product:publish', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2011);

-- ------------------------------------------------------------
-- 2. 角色菜单权限：平台管理员授予新增的商品管理菜单及按钮
--    （社区团长不授予平台管理功能，后续团长业务菜单按需追加）
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2006, 2008, 2009, 2010, 2011)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 字典
-- ------------------------------------------------------------
-- 3.1 商品上下架状态：0草稿 1已上架 2已下架
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '商品上下架状态', 'dd_product_publish_status', '0', 'admin', sysdate(), '商品发布状态：0草稿 1已上架 2已下架'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_product_publish_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '草稿', '0', 'dd_product_publish_status', '', 'info', 'Y', '0', 'admin', sysdate(), '草稿状态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_product_publish_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '已上架', '1', 'dd_product_publish_status', '', 'success', 'N', '0', 'admin', sysdate(), '已上架状态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_product_publish_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '已下架', '2', 'dd_product_publish_status', '', 'warning', 'N', '0', 'admin', sysdate(), '已下架状态'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_product_publish_status' AND dict_value = '2');

-- 3.2 商品推荐状态：0否 1是
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '商品推荐状态', 'dd_recommend', '0', 'admin', sysdate(), '商品是否推荐：0否 1是'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_recommend');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '推荐', '1', 'dd_recommend', '', 'success', 'N', '0', 'admin', sysdate(), '推荐'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_recommend' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '不推荐', '0', 'dd_recommend', '', 'info', 'Y', '0', 'admin', sysdate(), '不推荐'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_recommend' AND dict_value = '0');

-- 3.3 商品储存类型：0未指定 1常温 2冷藏 3冷冻
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '商品储存类型', 'dd_storage_type', '0', 'admin', sysdate(), '商品储存类型：0未指定 1常温 2冷藏 3冷冻'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_storage_type');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '未指定', '0', 'dd_storage_type', '', 'info', 'Y', '0', 'admin', sysdate(), '未指定'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_storage_type' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '常温', '1', 'dd_storage_type', '', '', 'N', '0', 'admin', sysdate(), '常温'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_storage_type' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '冷藏', '2', 'dd_storage_type', '', '', 'N', '0', 'admin', sysdate(), '冷藏'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_storage_type' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 4, '冷冻', '3', 'dd_storage_type', '', '', 'N', '0', 'admin', sysdate(), '冷冻'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_storage_type' AND dict_value = '3');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, menu_type, perms FROM sys_menu WHERE menu_id IN (2006, 2008, 2009, 2010, 2011);
-- SELECT r.role_key, m.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id JOIN sys_menu m ON m.menu_id = rm.menu_id WHERE m.menu_id IN (2006, 2008, 2009, 2010, 2011);
-- SELECT dict_type, dict_value, dict_label FROM sys_dict_data WHERE dict_type IN ('dd_product_publish_status', 'dd_recommend', 'dd_storage_type');
-- ------------------------------------------------------------
