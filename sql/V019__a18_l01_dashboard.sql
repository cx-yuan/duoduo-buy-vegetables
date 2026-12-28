-- ============================================================
-- V019：A18 平台管理员首页工作台 + L01 社区团长首页工作台
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增权限配置与索引，不删除/修改历史业务数据，不修改历史SQL
--   2. 首页继续使用现有 /index 路由，不新增首页菜单；
--      仅新增两个隐藏按钮权限（menu_type='F'）分别授予对应角色：
--        menu_id 2320 平台工作台统计  dd:dashboard:platform  -> platform_admin（挂在 2200 商城运营下）
--        menu_id 2321 团长工作台统计  dd:dashboard:leader    -> community_leader（挂在 2120 团长中心下）
--      普通团长不拥有 dd:dashboard:platform，平台管理员不拥有 dd:dashboard:leader；
--      后端接口同时校验权限标识与角色，前端角色条件渲染不作为权限边界
--   3. 新增查询索引（幂等）：
--        dd_order.idx_order_pay_time (is_delete, pay_time)         支撑支付金额/支付订单数按 pay_time 自然日聚合
--        dd_refund.idx_refund_refund_time (is_delete, status, refund_time) 支撑已退款金额按 refund_time 自然日聚合
--   4. 执行顺序：需已执行 V007（2120 团长中心）与 V010（2200 商城运营）；
--      执行后需重新登录后台账号（或刷新权限缓存）使新增权限生效
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 隐藏按钮权限：平台工作台统计（仅平台管理员）
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2320, '平台工作台统计', 2200, 8, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:dashboard:platform', '#', 'admin', sysdate(), '平台管理员首页工作台只读统计接口权限'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2320);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2320)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 2. 隐藏按钮权限：团长工作台统计（仅社区团长）
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2321, '团长工作台统计', 2120, 7, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:dashboard:leader', '#', 'admin', sysdate(), '社区团长首页工作台只读统计接口权限'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2321);

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND m.menu_id IN (2321)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 3. 索引：dd_order 支付时间聚合查询（幂等）
-- ------------------------------------------------------------
SET @idx_order_pay_time_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_order'
      AND index_name = 'idx_order_pay_time'
);
SET @ddl := IF(@idx_order_pay_time_exists = 0,
    'ALTER TABLE dd_order ADD KEY idx_order_pay_time (is_delete, pay_time)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 4. 索引：dd_refund 退款时间聚合查询（幂等）
-- ------------------------------------------------------------
SET @idx_refund_refund_time_exists := (
    SELECT COUNT(1)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_refund'
      AND index_name = 'idx_refund_refund_time'
);
SET @ddl := IF(@idx_refund_refund_time_exists = 0,
    'ALTER TABLE dd_refund ADD KEY idx_refund_refund_time (is_delete, status, refund_time)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, menu_type, perms FROM sys_menu WHERE menu_id IN (2320, 2321);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2320, 2321) ORDER BY r.role_key, rm.menu_id;
-- SHOW INDEX FROM dd_order WHERE Key_name = 'idx_order_pay_time';
-- SHOW INDEX FROM dd_refund WHERE Key_name = 'idx_refund_refund_time';
-- ------------------------------------------------------------
