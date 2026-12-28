-- ============================================================
-- V013：A11 后台配送管理 + L03 团长配送收货 + L04 团长自提订单管理
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据
--   2. 复用现有表结构（dd_delivery_batch / dd_delivery_batch_order / dd_order / dd_order_item / dd_pickup_point），
--      不新增业务表、不修改表结构；依赖已有唯一索引：
--        uk_delivery_order(order_id)        同一订单只能加入一个配送批次
--        uk_delivery_batch_no(batch_no)     配送批次编号唯一
--        uk_order_pickup_code(pickup_code)  提货码唯一
--      依赖已有索引 idx_order_pickup(pickup_point_id, pickup_date, order_status) 支撑待配送汇总查询
--   3. 平台管理员（platform_admin）：在 V010 的 2200 商城运营目录下新增：
--        menu_id 2220 配送管理     dd:delivery:list      （组件 dd/delivery/index）
--        menu_id 2221 配送查询     dd:delivery:query     （分组/批次详情）
--        menu_id 2222 创建批次     dd:delivery:create
--        menu_id 2223 确认发货     dd:delivery:dispatch
--   4. 社区团长（community_leader）：在 V007 的 2120 团长中心目录下新增：
--        menu_id 2230 配送收货     dd:leaderDelivery:list    （组件 dd/leaderDelivery/index）
--        menu_id 2231 批次详情     dd:leaderDelivery:query
--        menu_id 2232 确认收货     dd:leaderDelivery:receive
--        menu_id 2240 自提订单     dd:leaderOrder:list       （组件 dd/leaderOrder/index）
--        menu_id 2241 订单详情     dd:leaderOrder:query
--   5. 新增字典 dd_delivery_batch_status（0待配送 1配送中 2已收货）；订单/支付状态复用 V011 的 dd_order_status / dd_pay_status
--   6. 执行顺序：需已执行 V007（2120 团长中心）与 V010（2200 商城运营）；
--      执行后在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增菜单权限与字典生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 平台管理员菜单：商城运营(2200) -> 配送管理(2220) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2220, '配送管理', 2200, 3, 'delivery', 'dd/delivery/index', '', 'DdDelivery', 1, 0, 'C', '0', '0', 'dd:delivery:list', 'guide', 'admin', sysdate(), '后台配送管理菜单（待配送汇总/配送批次/确认发货）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2220);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2221, '配送查询', 2220, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:delivery:query', '#', 'admin', sysdate(), '待配送分组详情/批次详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2221);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2222, '创建批次', 2220, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:delivery:create', '#', 'admin', sysdate(), '创建配送批次'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2222);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2223, '确认发货', 2220, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:delivery:dispatch', '#', 'admin', sysdate(), '配送批次确认发货'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2223);

-- ------------------------------------------------------------
-- 2. 社区团长菜单：团长中心(2120) -> 配送收货(2230) / 自提订单(2240) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2230, '配送收货', 2120, 2, 'delivery', 'dd/leaderDelivery/index', '', 'DdLeaderDelivery', 1, 0, 'C', '0', '0', 'dd:leaderDelivery:list', 'log', 'admin', sysdate(), '团长端配送收货菜单'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2230);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2231, '批次详情', 2230, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderDelivery:query', '#', 'admin', sysdate(), '团长端配送批次详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2231);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2232, '确认收货', 2230, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderDelivery:receive', '#', 'admin', sysdate(), '团长确认配送批次收货'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2232);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2240, '自提订单', 2120, 3, 'order', 'dd/leaderOrder/index', '', 'DdLeaderOrder', 1, 0, 'C', '0', '0', 'dd:leaderOrder:list', 'list', 'admin', sysdate(), '团长端自提订单管理菜单（只读）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2240);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2241, '订单详情', 2240, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderOrder:query', '#', 'admin', sysdate(), '团长端订单详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2241);

-- ------------------------------------------------------------
-- 3. 角色菜单授权
--    平台管理员：配送管理及按钮
--    社区团长：配送收货 / 自提订单及按钮
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2220, 2221, 2222, 2223)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND m.menu_id IN (2230, 2231, 2232, 2240, 2241)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 4. 字典：配送批次状态（0待配送 1配送中 2已收货）
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '配送批次状态', 'dd_delivery_batch_status', '0', 'admin', sysdate(), '配送批次状态：0待配送 1配送中 2已收货'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_delivery_batch_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '待配送', '0', 'dd_delivery_batch_status', '', 'warning', 'Y', '0', 'admin', sysdate(), '待配送'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_delivery_batch_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '配送中', '1', 'dd_delivery_batch_status', '', 'primary', 'N', '0', 'admin', sysdate(), '配送中'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_delivery_batch_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '已收货', '2', 'dd_delivery_batch_status', '', 'success', 'N', '0', 'admin', sysdate(), '已收货'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_delivery_batch_status' AND dict_value = '2');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2220, 2221, 2222, 2223, 2230, 2231, 2232, 2240, 2241);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2220, 2221, 2222, 2223, 2230, 2231, 2232, 2240, 2241) ORDER BY r.role_key, rm.menu_id;
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type = 'dd_delivery_batch_status' ORDER BY dict_sort;
-- ------------------------------------------------------------
