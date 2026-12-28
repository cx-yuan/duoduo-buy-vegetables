-- ============================================================
-- V016：A14 平台管理员售后退款管理 + C12 消费者售后退款 + L07 社区团长售后记录
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；只新增数据，不删除、不清空现有数据，不修改历史SQL
--   2. 复用现有业务表 dd_refund / dd_order / dd_order_item / dd_product_stock / dd_product_stock_log /
--      dd_delivery_batch / dd_delivery_batch_order / dd_pickup_verify_log，不新增业务表、字段或约束
--      （dd_refund 已有 uk_refund_no、idx_refund_order(order_id,status)、idx_refund_user(user_id,create_time)、
--       idx_refund_status(status,create_time)）
--   3. 平台管理员（platform_admin）：在 V010 的 2200 商城运营目录下新增：
--        menu_id 2290 售后退款管理   dd:refund:list      （组件 dd/refund/index）
--        menu_id 2291 退款查询       dd:refund:query
--        menu_id 2292 退款审核       dd:refund:audit
--        menu_id 2293 模拟退款       dd:refund:execute
--   4. 社区团长（community_leader）：在 V007 的 2120 团长中心目录下新增：
--        menu_id 2300 售后记录       dd:leaderRefund:list （组件 dd/leaderRefund/index，只读）
--   5. 新增字典 dd_refund_status（0待审核 1待退款(审核通过) 2审核拒绝 3已退款）；
--      订单/支付/库存流水字典复用已有 dd_order_status / dd_pay_status / dd_stock_change_type
--   6. 执行顺序：需已执行 V007（2120 团长中心）与 V010（2200 商城运营）；
--      执行后在「系统管理 → 字典管理」刷新缓存（或重启 jsj-admin）使新增菜单权限与字典生效
--   7. 售后凭证存储目录由 jsj-service application-common.yml 中 jsj.file.refund-proof-dir 统一配置
--      （默认 D:/jsj/uploadPath/refund-proof，可用环境变量 REFUND_PROOF_DIR 覆盖），两个后端共享同一目录
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 平台管理员菜单：商城运营(2200) -> 售后退款管理(2290) 及按钮
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2290, '售后退款管理', 2200, 6, 'refund', 'dd/refund/index', '', 'DdRefund', 1, 0, 'C', '0', '0', 'dd:refund:list', 'money', 'admin', sysdate(), '后台售后退款管理菜单（查询/审核/模拟退款）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2290);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2291, '退款查询', 2290, 1, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:refund:query', '#', 'admin', sysdate(), '退款详情及售后凭证受控预览'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2291);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2292, '退款审核', 2290, 2, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:refund:audit', '#', 'admin', sysdate(), '售后退款审核通过或拒绝'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2292);

INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2293, '模拟退款', 2290, 3, '', NULL, '', '', 1, 0, 'F', '0', '0', 'dd:refund:execute', '#', 'admin', sysdate(), '审核通过后退款执行（模拟退款）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2293);

-- ------------------------------------------------------------
-- 2. 社区团长菜单：团长中心(2120) -> 售后记录(2300)（只读）
-- ------------------------------------------------------------
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, query, route_name, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
SELECT 2300, '售后记录', 2120, 6, 'refund', 'dd/leaderRefund/index', '', 'DdLeaderRefund', 1, 0, 'C', '0', '0', 'dd:leaderRefund:list', 'money', 'admin', sysdate(), '团长端售后记录菜单（只读，仅本人所属自提点）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_menu WHERE menu_id = 2300);

-- ------------------------------------------------------------
-- 3. 角色菜单授权
--    平台管理员：售后退款管理及按钮
--    社区团长：售后记录（只读）
-- ------------------------------------------------------------
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'platform_admin'
  AND r.del_flag = '0'
  AND m.menu_id IN (2290, 2291, 2292, 2293)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE r.role_key = 'community_leader'
  AND r.del_flag = '0'
  AND m.menu_id IN (2300)
  AND NOT EXISTS (
      SELECT 1 FROM sys_role_menu rm WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ------------------------------------------------------------
-- 4. 字典：退款状态（0待审核 1待退款(审核通过) 2审核拒绝 3已退款）
-- ------------------------------------------------------------
INSERT INTO sys_dict_type (dict_name, dict_type, status, create_by, create_time, remark)
SELECT '退款状态', 'dd_refund_status', '0', 'admin', sysdate(), '退款状态：0待审核 1待退款(审核通过) 2审核拒绝 3已退款'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_type WHERE dict_type = 'dd_refund_status');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 1, '待审核', '0', 'dd_refund_status', '', 'warning', 'Y', '0', 'admin', sysdate(), '待审核'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_refund_status' AND dict_value = '0');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 2, '待退款', '1', 'dd_refund_status', '', 'primary', 'N', '0', 'admin', sysdate(), '审核通过（待退款）'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_refund_status' AND dict_value = '1');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 3, '审核拒绝', '2', 'dd_refund_status', '', 'danger', 'N', '0', 'admin', sysdate(), '审核拒绝'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_refund_status' AND dict_value = '2');

INSERT INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, css_class, list_class, is_default, status, create_by, create_time, remark)
SELECT 4, '已退款', '3', 'dd_refund_status', '', 'success', 'N', '0', 'admin', sysdate(), '已退款'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_dict_data WHERE dict_type = 'dd_refund_status' AND dict_value = '3');

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SELECT menu_id, menu_name, parent_id, path, component, menu_type, perms FROM sys_menu WHERE menu_id IN (2290, 2291, 2292, 2293, 2300);
-- SELECT r.role_key, rm.menu_id FROM sys_role_menu rm JOIN sys_role r ON r.role_id = rm.role_id WHERE rm.menu_id IN (2290, 2291, 2292, 2293, 2300) ORDER BY r.role_key, rm.menu_id;
-- SELECT dict_type, dict_label, dict_value, list_class FROM sys_dict_data WHERE dict_type = 'dd_refund_status' ORDER BY dict_sort;
-- ------------------------------------------------------------
