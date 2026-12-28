-- ============================================================
-- V015：A12 后台配送异常管理 + L06 团长配送异常反馈
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据，不修改历史SQL
--   2. 复用现有业务表 dd_delivery_feedback / dd_delivery_batch / dd_delivery_batch_order / dd_order /
--      dd_order_item / dd_pickup_point / dd_leader，不新增业务表、字段、约束或索引
--      （dd_delivery_feedback 已有 idx_delivery_feedback_batch(batch_id)、idx_delivery_feedback_point(pickup_point_id, create_time)）
--   3. 平台管理员（platform_admin）：在 V010 的 2200 商城运营目录下新增：
--        menu_id 2270 配送异常管理   dd:deliveryFeedback:list    （组件 dd/deliveryFeedback/index）
--        menu_id 2271 异常查询       dd:deliveryFeedback:query
--   4. 社区团长（community_leader）：在 V007 的 2120 团长中心目录下新增：
--        menu_id 2280 配送异常反馈   dd:leaderFeedback:list      （组件 dd/leaderFeedback/index）
--        menu_id 2281 新增反馈       dd:leaderFeedback:add
--        menu_id 2282 反馈查询       dd:leaderFeedback:query
--   5. 新增字典 dd_delivery_feedback_type（1商品短缺 2商品破损 3其他异常）
--   6. 执行顺序：需已执行 V007（2120 团长中心）与 V010（2200 商城运营）；
--      执行后在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增菜单权限与字典生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 平台管理员菜单：商城运营(2200) -> 配送异常管理(2270) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2270, '配送异常管理', 2200, 5, 'deliveryFeedback', 'dd/deliveryFeedback/index', '', 'DdDeliveryFeedback', 1, 0, 'C', '0', '0', 'dd:deliveryFeedback:list', 'message', 'admin', sysdate(), '后台配送异常管理菜单（只读查询与追溯）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2270);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2271, '异常查询', 2270, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:deliveryFeedback:query', '#', 'admin', sysdate(), '配送异常反馈详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2271);

-- ------------------------------------------------------------
-- 2. 社区团长菜单：团长中心(2120) -> 配送异常反馈(2280) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2280, '配送异常反馈', 2120, 5, 'feedback', 'dd/leaderFeedback/index', '', 'DdLeaderFeedback', 1, 0, 'C', '0', '0', 'dd:leaderFeedback:list', 'message', 'admin', sysdate(), '团长端配送异常反馈菜单（新增与历史记录查询）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2280);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2281, '新增反馈', 2280, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderFeedback:add', '#', 'admin', sysdate(), '团长新增配送异常反馈'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2281);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2282, '反馈查询', 2280, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:leaderFeedback:query', '#', 'admin', sysdate(), '团长批次汇总/反馈详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2282);

-- ------------------------------------------------------------
-- 3. 角色菜单授权
--    平台管理员：配送异常管理及按钮
--    社区团长：配送异常反馈及按钮
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2270, 2271)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND m.menu_id IN (2280, 2281, 2282)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 4. 字典：配送异常类型（1商品短缺 2商品破损 3其他异常）
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '配送异常类型', 'dd_delivery_feedback_type', '0', 'admin', sysdate(), '配送异常类型：1商品短缺 2商品破损 3其他异常'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_delivery_feedback_type');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '商品短缺', '1', 'dd_delivery_feedback_type', '', 'warning', 'Y', '0', 'admin', sysdate(), '商品短缺'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_delivery_feedback_type' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '商品破损', '2', 'dd_delivery_feedback_type', '', 'danger', 'N', '0', 'admin', sysdate(), '商品破损'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_delivery_feedback_type' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '其他异常', '3', 'dd_delivery_feedback_type', '', 'info', 'N', '0', 'admin', sysdate(), '其他异常'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_delivery_feedback_type' AND dict_value = '3');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2270, 2271, 2280, 2281, 2282);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2270, 2271, 2280, 2281, 2282) ORDER BY r.role_key, rm.menu_id;
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type = 'dd_delivery_feedback_type' ORDER BY dict_sort;
-- ------------------------------------------------------------
