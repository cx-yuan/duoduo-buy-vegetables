-- ============================================================
-- V005：A04 库存管理 + A05 库存流水（菜单 / 按钮权限 / 字典）
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 沿用 V003/V004 菜单体系：2000 商品管理（目录）下新增 2012 库存管理、2013 库存流水
--   3. 权限标识：dd:stock:query / dd:stock:init / dd:stock:inbound / dd:stock:adjust /
--      dd:stock:warning / dd:stockLog:list
--   4. 仅平台管理员（platform_admin）授予库存相关菜单与按钮
--   5. 执行后请在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增字典生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 菜单：2012 库存管理（菜单）
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2012, '库存管理', 2000, 3, 'stock', 'dd/stock/index', '', 'DdStock', 1, 0, 'C', '0', '0', 'dd:stock:query', 'table', 'admin', sysdate(), '库存管理菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2012);

-- 2013 库存流水（菜单，只读查询）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2013, '库存流水', 2000, 4, 'stock-log', 'dd/stock/log/index', '', 'DdStockLog', 1, 0, 'C', '0', '0', 'dd:stockLog:list', 'log', 'admin', sysdate(), '库存流水菜单（只读）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2013);

-- 2014 库存初始化（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2014, '库存初始化', 2012, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:stock:init', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2014);

-- 2015 商品入库（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2015, '商品入库', 2012, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:stock:inbound', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2015);

-- 2016 盘点调整（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2016, '盘点调整', 2012, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:stock:adjust', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2016);

-- 2017 预警设置（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2017, '预警设置', 2012, 4, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:stock:warning', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2017);

-- ------------------------------------------------------------
-- 2. 角色菜单权限：仅平台管理员授予库存管理、库存流水及按钮
--    （社区团长不授予平台管理功能）
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2012, 2013, 2014, 2015, 2016, 2017)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 字典
-- ------------------------------------------------------------
-- 3.1 库存状态：0未初始化 1缺货 2库存预警 3库存正常（根据库存数据动态判断，不落库）
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '库存状态', 'dd_stock_status', '0', 'admin', sysdate(), '库存状态：0未初始化 1缺货 2库存预警 3库存正常'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_stock_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '未初始化', '0', 'dd_stock_status', '', 'info', 'N', '0', 'admin', sysdate(), '尚未建立库存记录'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '缺货', '1', 'dd_stock_status', '', 'danger', 'N', '0', 'admin', sysdate(), '当前库存等于0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '库存预警', '2', 'dd_stock_status', '', 'warning', 'N', '0', 'admin', sysdate(), '当前库存大于0且小于等于预警数量'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_status' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 4, '库存正常', '3', 'dd_stock_status', '', 'success', 'N', '0', 'admin', sysdate(), '当前库存大于预警数量'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_status' AND dict_value = '3');

-- 3.2 库存变动类型：1初始化 2入库 3盘点调整 4下单扣减 5取消返还 6退款返还
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '库存变动类型', 'dd_stock_change_type', '0', 'admin', sysdate(), '库存流水变动类型：1初始化 2入库 3盘点调整 4下单扣减 5取消返还 6退款返还'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_stock_change_type');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '库存初始化', '1', 'dd_stock_change_type', '', 'info', 'N', '0', 'admin', sysdate(), '库存初始化'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_change_type' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '商品入库', '2', 'dd_stock_change_type', '', 'success', 'N', '0', 'admin', sysdate(), '商品入库'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_change_type' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '盘点调整', '3', 'dd_stock_change_type', '', 'warning', 'N', '0', 'admin', sysdate(), '盘点调整'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_change_type' AND dict_value = '3');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 4, '下单扣减', '4', 'dd_stock_change_type', '', 'danger', 'N', '0', 'admin', sysdate(), '下单扣减（后续订单模块使用）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_change_type' AND dict_value = '4');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 5, '取消返还', '5', 'dd_stock_change_type', '', 'primary', 'N', '0', 'admin', sysdate(), '取消返还（后续订单模块使用）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_change_type' AND dict_value = '5');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 6, '退款返还', '6', 'dd_stock_change_type', '', 'primary', 'N', '0', 'admin', sysdate(), '退款返还（后续退款模块使用）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_stock_change_type' AND dict_value = '6');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, menu_type, perms FROM sys_menu WHERE menu_id BETWEEN 2012 AND 2017;
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id BETWEEN 2012 AND 2017;
-- SELECT dict_type, dict_value, dict_label FROM sys_dict_data WHERE dict_type IN ('dd_stock_status', 'dd_stock_change_type');
-- ------------------------------------------------------------
