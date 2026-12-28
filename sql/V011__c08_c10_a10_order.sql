-- ============================================================
-- V011：C08/C09/C10 订单结算/模拟支付/我的订单 + A10 后台订单管理
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；不修改历史建表脚本、不新增业务表
--   2. dd_order 增加客户端幂等请求标识与业务参数摘要字段，并建立 (user_id, client_request_id) 唯一索引，
--      实现「相同请求重试返回原订单、不同业务参数复用同一标识拒绝」的真正幂等控制
--   3. 新增后台订单管理菜单（挂载于 V010 的 2200 商城运营目录下）及按钮权限：
--        menu_id 2210 订单管理 dd:order:list
--        menu_id 2211 订单查询 dd:order:query
--      仅授权平台管理员（platform_admin），不向社区团长开放
--   4. 新增字典 dd_order_status（0待支付 1待配送 2配送中 3待自提 4已完成 5已取消 6已退款）
--      与 dd_pay_status（0未支付 1已支付 2已退款）
--   5. 执行顺序：需先执行 V010（2200 商城运营目录）；执行后在「系统管理 → 字典管理」刷新缓存或重启 jsj-admin
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 订单幂等字段（可重复执行）
-- ------------------------------------------------------------
SET @col_request_id_exists := (
    SELECT COUNT(1)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_order'
      AND column_name = 'client_request_id'
);
SET @ddl := IF(@col_request_id_exists = 0,
    'ALTER TABLE dd_order ADD COLUMN client_request_id VARCHAR(64) DEFAULT NULL COMMENT ''客户端幂等请求标识'' AFTER remark',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_request_hash_exists := (
    SELECT COUNT(1)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_order'
      AND column_name = 'request_hash'
);
SET @ddl := IF(@col_request_hash_exists = 0,
    'ALTER TABLE dd_order ADD COLUMN request_hash VARCHAR(64) DEFAULT NULL COMMENT ''下单业务参数摘要（幂等校验）'' AFTER client_request_id',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 同一用户 + 客户端请求标识唯一（历史数据 client_request_id 为 NULL，不受影响）
SET @uk_order_user_request_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_order'
      AND index_name = 'uk_order_user_request'
);
SET @ddl := IF(@uk_order_user_request_exists = 0,
    'ALTER TABLE dd_order ADD UNIQUE KEY uk_order_user_request (user_id, client_request_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 后台订单列表按支付状态/下单时间查询辅助索引（幂等）
SET @idx_order_create_time_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_order'
      AND index_name = 'idx_order_create_time'
);
SET @ddl := IF(@idx_order_create_time_exists = 0,
    'ALTER TABLE dd_order ADD KEY idx_order_create_time (create_time)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_order_pay_status_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_order'
      AND index_name = 'idx_order_pay_status'
);
SET @ddl := IF(@idx_order_pay_status_exists = 0,
    'ALTER TABLE dd_order ADD KEY idx_order_pay_status (pay_status, create_time)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 2. 菜单与按钮权限（2210-2211，避免与历史菜单ID冲突）
-- ------------------------------------------------------------
-- 2210 订单管理（菜单，挂载于 2200 商城运营）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2210, '订单管理', 2200, 2, 'order', 'dd/order/index', '', 'DdOrder', 1, 0, 'C', '0', '0', 'dd:order:list', 'list', 'admin', sysdate(), '后台订单管理菜单（只读）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2210);

-- 2211 订单查询（按钮）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2211, '订单查询', 2210, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:order:query', '#', 'admin', sysdate(), ''
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2211);

-- ------------------------------------------------------------
-- 3. 角色菜单授权：仅平台管理员
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2210, 2211)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 4. 字典：订单状态
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '订单状态', 'dd_order_status', '0', 'admin', sysdate(), '订单状态：0待支付 1待配送 2配送中 3待自提 4已完成 5已取消 6已退款'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_order_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '待支付', '0', 'dd_order_status', '', 'warning', 'Y', '0', 'admin', sysdate(), '待支付'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '待配送', '1', 'dd_order_status', '', 'primary', 'N', '0', 'admin', sysdate(), '待配送'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '配送中', '2', 'dd_order_status', '', 'primary', 'N', '0', 'admin', sysdate(), '配送中'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 4, '待自提', '3', 'dd_order_status', '', 'success', 'N', '0', 'admin', sysdate(), '待自提'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '3');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 5, '已完成', '4', 'dd_order_status', '', 'success', 'N', '0', 'admin', sysdate(), '已完成'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '4');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 6, '已取消', '5', 'dd_order_status', '', 'info', 'N', '0', 'admin', sysdate(), '已取消'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '5');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 7, '已退款', '6', 'dd_order_status', '', 'danger', 'N', '0', 'admin', sysdate(), '已退款'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_order_status' AND dict_value = '6');

-- ------------------------------------------------------------
-- 5. 字典：支付状态
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '支付状态', 'dd_pay_status', '0', 'admin', sysdate(), '支付状态：0未支付 1已支付 2已退款'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_pay_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '未支付', '0', 'dd_pay_status', '', 'warning', 'Y', '0', 'admin', sysdate(), '未支付'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_pay_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '已支付', '1', 'dd_pay_status', '', 'success', 'N', '0', 'admin', sysdate(), '已支付'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_pay_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '已退款', '2', 'dd_pay_status', '', 'danger', 'N', '0', 'admin', sysdate(), '已退款'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_pay_status' AND dict_value = '2');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SHOW COLUMNS FROM dd_order LIKE 'client_request_id';
-- SHOW COLUMNS FROM dd_order LIKE 'request_hash';
-- SHOW INDEX FROM dd_order WHERE Key_name IN ('uk_order_user_request', 'idx_order_create_time', 'idx_order_pay_status');
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2210, 2211);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2210, 2211);
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type IN ('dd_order_status', 'dd_pay_status') ORDER BY dict_type, dict_sort;
-- ------------------------------------------------------------
