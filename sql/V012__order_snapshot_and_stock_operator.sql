-- ============================================================
-- V012：订单规格快照长度扩展 + 库存流水操作人类型
-- 目标库：ddmc
-- 说明：
--   1. 增量脚本，可重复执行；不修改历史建表脚本、不新增业务表
--   2. 商品最多 5 个销售规格，每个规格值最多 64 字符，组合文本最大约 332 字符；
--      原 dd_order_item.spec_text VARCHAR(255) 不足，扩展为 VARCHAR(512)，禁止截断规格快照
--   3. dd_product_stock_log 增加 operator_type（1后台用户 sys_user，2消费者 user），
--      避免两套用户ID混用导致操作人显示错误；历史下单扣减(4)/取消返还(5)流水由消费者产生，迁移为 2
--   4. 执行后无需刷新字典缓存
-- ============================================================
USE `ddmc`;

-- ------------------------------------------------------------
-- 1. 订单明细规格快照长度扩展（可重复执行）
-- ------------------------------------------------------------
ALTER TABLE dd_order_item
    MODIFY COLUMN spec_text VARCHAR(512) DEFAULT NULL COMMENT '商品规格快照';

-- ------------------------------------------------------------
-- 2. 库存流水操作人类型（可重复执行）
-- ------------------------------------------------------------
SET @col_operator_type_exists := (
    SELECT COUNT(1)
    FROM information_schema.columns
    WHERE table_schema = DATABASE()
      AND table_name = 'dd_product_stock_log'
      AND column_name = 'operator_type'
);
SET @ddl := IF(@col_operator_type_exists = 0,
    'ALTER TABLE dd_product_stock_log ADD COLUMN operator_type TINYINT NOT NULL DEFAULT 1 COMMENT ''操作人类型：1后台用户，2消费者'' AFTER remark',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 历史订单相关流水（下单扣减4 / 取消返还5）由消费者操作，修正为消费者身份
UPDATE dd_product_stock_log l
SET l.operator_type = 2
WHERE l.change_type IN (4, 5)
  AND l.operator_type = 1
  AND EXISTS (SELECT 1 FROM `user` u WHERE u.id = l.create_by);

-- ------------------------------------------------------------
-- 执行后核对（可手动执行）：
-- SHOW COLUMNS FROM dd_order_item LIKE 'spec_text';
-- SHOW COLUMNS FROM dd_product_stock_log LIKE 'operator_type';
-- SELECT operator_type, change_type, COUNT(1) FROM dd_product_stock_log GROUP BY operator_type, change_type;
-- ------------------------------------------------------------
