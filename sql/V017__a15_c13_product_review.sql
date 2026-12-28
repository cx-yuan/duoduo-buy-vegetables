-- ============================================================
-- V017：A15 平台商品评价管理 + C13 消费者商品评价
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据，不修改历史SQL
--   2. 复用现有业务表 dd_product_review（已有 uk_review_order_item(order_item_id)、
--      idx_review_spu(spu_id,status,create_time)、idx_review_user(user_id,create_time)），
--      不新增业务表、字段或约束
--   3. 平台管理员（platform_admin）：在 V010 的 2200 商城运营目录下新增：
--        menu_id 2310 商品评价管理   dd:review:list      （组件 dd/review/index）
--        menu_id 2311 评价查询       dd:review:query
--        menu_id 2312 评价显隐       dd:review:status
--      仅授权平台管理员，不向社区团长开放
--   4. 新增字典 dd_review_status（0隐藏 1显示）；订单/支付状态复用已有 dd_order_status / dd_pay_status
--   5. 执行顺序：需已执行 V010（2200 商城运营）；
--      执行后在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增菜单权限与字典生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 平台管理员菜单：商城运营(2200) -> 商品评价管理(2310) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2310, '商品评价管理', 2200, 7, 'review', 'dd/review/index', '', 'DdReview', 1, 0, 'C', '0', '0', 'dd:review:list', 'star', 'admin', sysdate(), '后台商品评价管理菜单（查询与展示状态管理）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2310);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2311, '评价查询', 2310, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:review:query', '#', 'admin', sysdate(), '商品评价详情查询'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2311);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2312, '评价显隐', 2310, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:review:status', '#', 'admin', sysdate(), '商品评价显示/隐藏（隐藏不等于删除）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2312);

-- ------------------------------------------------------------
-- 2. 角色菜单授权：仅平台管理员
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2310, 2311, 2312)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 字典：评价展示状态（0隐藏 1显示）
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '评价展示状态', 'dd_review_status', '0', 'admin', sysdate(), '评价展示状态：0隐藏 1显示'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_review_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '隐藏', '0', 'dd_review_status', '', 'info', 'N', '0', 'admin', sysdate(), '隐藏（不公开展示，不等于删除）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_review_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '显示', '1', 'dd_review_status', '', 'success', 'Y', '0', 'admin', sysdate(), '显示（公开展示）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_review_status' AND dict_value = '1');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2310, 2311, 2312);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2310, 2311, 2312) ORDER BY r.role_key, rm.menu_id;
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type = 'dd_review_status' ORDER BY dict_sort;
-- ------------------------------------------------------------
