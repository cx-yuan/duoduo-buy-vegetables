-- ============================================================
-- 多多买菜 —— 全业务表测试数据（仅供本地开发/演示环境使用）
-- 生成时间：2026-12-28
-- 目标库：ddmc（需已按顺序执行 admin.sql、mini.sql、V001~V019）
--
-- 内容覆盖：
--   商品：16 个分类（6 个一级 + 10 个二级）、14 个 SPU（12 上架 / 1 草稿 / 1 下架）、23 个 SKU、
--         规格/规格值/SKU规格关联、商品展示图与详情图、库存与库存流水（含初始化/入库/盘点/下单/取消返还/退款返还）
--   团长与自提点：3 个团长（2 启用 1 停用）、4 个自提点（3 启用 1 停用）、3 条团长入驻申请（待审核/通过/拒绝）
--   消费者：6 个用户（1 个禁用测试）、常用自提点、购物车、收藏、团长入驻申请
--   交易：18 笔订单覆盖 待支付/待配送/配送中/待自提/已完成/已取消/已退款，
--         含 7 个配送批次（待配送/配送中/已收货）、配送异常反馈、4 条真实核销记录、
--         6 条退款申请（待审核/审核通过/审核拒绝/已退款）、4 条商品评价（含 1 条后台隐藏）
--   运营：4 条轮播图（3 启用 1 停用）、4 条商城公告（3 正常 1 关闭）
--   账号：后台团长账号 leader_wang / leader_liu（默认密码 admin123）；
--         演示账号 community_leader（admin123）已绑定团长张建国与自提点，可直接登录团长端查看数据
--
-- 图片位置（默认 D:/jsj/uploadPath，与 jsj-admin ruoyi.profile 一致）：
--   /profile/upload/2026/12/28/...      -> upload/2026/12/28/...
--   /profile/avatar/consumer/{userId}/  -> avatar/consumer/{userId}/
--   /profile/avatar/seed/               -> avatar/seed/
--   refund-proof/{userId}/...           -> refund-proof/{userId}/...（非公开，仅受控接口访问）
--
-- 注意：脚本会先清理本脚本固定 ID 区间内的旧测试数据，再重新写入；请勿在生产库执行。
-- 未连接数据库、未执行本脚本；请手动执行：mysql -u root -p ddmc < sql/testdata/ddmc_business_test_data.sql
-- ============================================================
SET NAMES utf8mb4;
USE `ddmc`;

START TRANSACTION;

-- ============================================================
-- 0. 清理本脚本固定 ID 区间内的旧测试数据（不影响其他业务数据）
-- ============================================================
DELETE FROM dd_product_review WHERE id BETWEEN 9931 AND 9934;
DELETE FROM dd_refund WHERE id BETWEEN 9921 AND 9926;
DELETE FROM dd_pickup_verify_log WHERE id BETWEEN 9911 AND 9914;
DELETE FROM dd_delivery_feedback WHERE id BETWEEN 9901 AND 9903;
DELETE FROM dd_delivery_batch_order WHERE id BETWEEN 9801 AND 9812;
DELETE FROM dd_delivery_batch WHERE id BETWEEN 9701 AND 9707;
DELETE FROM dd_order_item WHERE id BETWEEN 9601 AND 9635;
DELETE FROM dd_order WHERE id BETWEEN 9501 AND 9518;
DELETE FROM dd_cart_item WHERE id BETWEEN 9401 AND 9407;
DELETE FROM dd_product_favorite WHERE id BETWEEN 9951 AND 9956;
DELETE FROM dd_user_pickup_point WHERE id BETWEEN 9301 AND 9305;
DELETE FROM dd_leader_application WHERE id BETWEEN 9201 AND 9203;
DELETE FROM dd_banner WHERE id BETWEEN 9941 AND 9944;
DELETE FROM dd_product_image WHERE id BETWEEN 7001 AND 7042;
DELETE FROM dd_product_sku_spec WHERE id BETWEEN 6001 AND 6022;
DELETE FROM dd_product_spec_value WHERE id BETWEEN 5001 AND 5020;
DELETE FROM dd_product_spec WHERE id BETWEEN 4001 AND 4011;
DELETE FROM dd_product_stock_log WHERE id BETWEEN 8101 AND 8199;
DELETE FROM dd_product_stock WHERE id BETWEEN 8001 AND 8023;
DELETE FROM dd_product_sku WHERE id BETWEEN 3001 AND 3023;
DELETE FROM dd_product_spu WHERE id BETWEEN 2001 AND 2014;
DELETE FROM dd_product_category WHERE id BETWEEN 1001 AND 1062;
DELETE FROM dd_pickup_point WHERE id BETWEEN 9101 AND 9104;
DELETE FROM dd_leader WHERE id BETWEEN 9001 AND 9003;
DELETE FROM user_sensitive_info WHERE user_id BETWEEN 800001 AND 800006;
DELETE FROM `user` WHERE id BETWEEN 800001 AND 800006;
DELETE FROM sys_user_role WHERE user_id IN (SELECT user_id FROM sys_user WHERE user_name IN ('leader_wang','leader_liu'));
DELETE FROM sys_user WHERE user_name IN ('leader_wang','leader_liu');
DELETE FROM sys_notice WHERE notice_id IN (20, 21, 22, 23);

-- ============================================================
-- 1. 后台团长账号（复用 V003 的 community_leader 角色；默认密码 admin123）
-- ============================================================
UPDATE sys_user SET nick_name = '张建国', phonenumber = '13900002001', email = 'zhangjianguo@example.com', sex = '0',
  avatar = '/profile/avatar/seed/leader_zhang.jpg' WHERE user_name = 'community_leader' AND del_flag = '0';
INSERT INTO sys_user (user_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, pwd_update_date, create_by, create_time, update_by, update_time, remark)
SELECT 2012, 103, 'leader_wang', '王秀英', '00', 'wangxiuying@example.com', '13900002002', '1', '/profile/avatar/seed/leader_wang.jpg', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '0', '0', CURDATE(), 'admin', CURDATE(), '', CURDATE(), '测试团长账号（默认密码 admin123）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'leader_wang' OR user_id = 2012);
INSERT INTO sys_user (user_id, dept_id, user_name, nick_name, user_type, email, phonenumber, sex, avatar, password, status, del_flag, pwd_update_date, create_by, create_time, update_by, update_time, remark)
SELECT 2013, 103, 'leader_liu', '刘志强', '00', 'liuzhiqiang@example.com', '13900002003', '0', '/profile/avatar/seed/leader_liu.jpg', '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2', '1', '0', CURDATE(), 'admin', CURDATE(), '', CURDATE(), '测试团长账号（已停用，用于测试禁用拦截）'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM sys_user WHERE user_name = 'leader_liu' OR user_id = 2013);
INSERT INTO sys_user_role (user_id, role_id)
SELECT u.user_id, r.role_id
FROM sys_user u
JOIN sys_role r ON r.role_key = 'community_leader' AND r.del_flag = '0'
WHERE u.user_name IN ('community_leader', 'leader_wang', 'leader_liu')
  AND NOT EXISTS (SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.user_id AND ur.role_id = r.role_id);

-- ============================================================
-- 2. 消费者用户（user / user_sensitive_info）
-- ============================================================
INSERT INTO `user` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (800001, '张小明', '/profile/avatar/consumer/800001/avatar.jpg', '喜欢新鲜蔬菜，注重健康饮食', 1, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'));
INSERT INTO `user` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (800002, '李小红', '/profile/avatar/consumer/800002/avatar.jpg', '爱做饭的宝妈，常回购水果和肉蛋', 1, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'));
INSERT INTO `user` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (800003, '王大力', '/profile/avatar/consumer/800003/avatar.jpg', '社区团购老用户，周末喜欢囤粮油', 1, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'));
INSERT INTO `user` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (800004, '赵小美', '/profile/avatar/consumer/800004/avatar.jpg', '热爱烘焙和轻食，关注乳品水果', 1, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'));
INSERT INTO `user` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (800005, '陈小刚', '/profile/avatar/consumer/800005/avatar.jpg', '账号已停用（测试禁用拦截）', 0, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'));
INSERT INTO `user` (id, nickname, avatar, bio, status, source_type, register_time, last_active_time, is_delete, create_time, update_time)
VALUES (800006, '刘小燕', '/profile/avatar/consumer/800006/avatar.jpg', '新注册用户，暂无历史订单', 1, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'));
INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (800001, '13800001001', 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'));
INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (800002, '13800001002', 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'));
INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (800003, '13800001003', 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'));
INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (800004, '13800001004', 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'));
INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (800005, '13800001005', 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'));
INSERT INTO user_sensitive_info (user_id, phone, is_delete, create_time, update_time)
VALUES (800006, '13800001006', 0, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'));

-- ============================================================
-- 3. 团长与自提点（dd_leader / dd_pickup_point）
-- ============================================================
INSERT INTO dd_leader (id, user_id, leader_name, phone, status, create_by, update_by, create_time, update_time, is_delete)
SELECT 9001, user_id, '张建国', '13900002001', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '09:00:00'), 0
FROM sys_user WHERE user_name = 'community_leader' AND del_flag = '0' ORDER BY user_id LIMIT 1;
INSERT INTO dd_leader (id, user_id, leader_name, phone, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9002, 2012, '王秀英', '13900002002', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0),
       (9003, 2013, '刘志强', '13900002003', 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 8 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 8 DAY), '09:00:00'), 0);
INSERT INTO dd_pickup_point (id, leader_id, point_code, point_name, province, city, district, address, contact_name, contact_phone, business_hours, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9101, 9001, 'PP001', '阳光花园东门自提点', '上海市', '上海市', '浦东新区', '张江路88号阳光花园东门便民店', '张建国', '13900002001', '07:00-21:00', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), 0);
INSERT INTO dd_pickup_point (id, leader_id, point_code, point_name, province, city, district, address, contact_name, contact_phone, business_hours, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9102, 9001, 'PP002', '绿城社区生活馆自提点', '上海市', '上海市', '浦东新区', '碧波路456号绿城生活馆一楼', '张建国', '13900002001', '07:30-20:30', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), 0);
INSERT INTO dd_pickup_point (id, leader_id, point_code, point_name, province, city, district, address, contact_name, contact_phone, business_hours, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9103, 9002, 'PP003', '幸福里社区驿站自提点', '上海市', '上海市', '徐汇区', '漕溪北路100弄幸福里驿站', '王秀英', '13900002002', '08:00-21:00', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), 0);
INSERT INTO dd_pickup_point (id, leader_id, point_code, point_name, province, city, district, address, contact_name, contact_phone, business_hours, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9104, 9003, 'PP004', '静安便民自提点（停用测试）', '上海市', '上海市', '静安区', '南京西路888号便民服务点', '刘志强', '13900002003', '09:00-18:00', 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '10:00:00'), 0);

-- ============================================================
-- 4. 团长入驻申请（dd_leader_application：待审核 / 已通过 / 已拒绝）
-- ============================================================
INSERT INTO dd_leader_application (id, user_id, applicant_name, phone, point_name, province, city, district, address, apply_remark, audit_status, audit_by, audit_time, audit_remark, leader_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9201, 800001, '张小明', '13800001001', '阳光花园东门自提点（新申请）', '上海市', '上海市', '浦东新区', '张江路88号阳光花园东门', '小区住户，有闲置门面可作自提点，每天可营业12小时', 0, NULL, NULL, NULL, NULL, NULL, 800001, NULL, TIMESTAMP(CURDATE(), '09:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_leader_application (id, user_id, applicant_name, phone, point_name, province, city, district, address, apply_remark, audit_status, audit_by, audit_time, audit_remark, leader_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9202, 800004, '赵小美', '13800001004', '幸福里社区自提点', '上海市', '上海市', '徐汇区', '漕溪北路100弄幸福里驿站', '已有便利店经营经验，可提供冷藏存放', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), '资料齐全，审核通过', 9002, 9103, 800004, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_leader_application (id, user_id, applicant_name, phone, point_name, province, city, district, address, apply_remark, audit_status, audit_by, audit_time, audit_remark, leader_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9203, 800003, '王大力', '13800001003', '静安便民自提点', '上海市', '上海市', '静安区', '南京西路附近', '社区门口有摊位，可代为收发', 2, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), '自提点地址信息不完整，请补充门牌号后重新申请', NULL, NULL, 800003, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), 0);

-- ============================================================
-- 5. 消费者常用自提点（dd_user_pickup_point）
-- ============================================================
INSERT INTO dd_user_pickup_point (id, user_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9301, 800001, 9101, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), 0);
INSERT INTO dd_user_pickup_point (id, user_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9302, 800002, 9101, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), 0);
INSERT INTO dd_user_pickup_point (id, user_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9303, 800003, 9103, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), 0);
INSERT INTO dd_user_pickup_point (id, user_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9304, 800004, 9103, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), 0);
INSERT INTO dd_user_pickup_point (id, user_id, pickup_point_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9305, 800006, 9102, 800006, 800006, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '10:00:00'), 0);

-- ============================================================
-- 6. 商品分类（dd_product_category）
-- ============================================================
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1001, 0, 'VEG', '新鲜蔬菜', '/profile/upload/2026/12/28/category/cat_veg.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1011, 1001, 'VEG_LEAF', '叶菜类', '/profile/upload/2026/12/28/product/2001_1.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1012, 1001, 'VEG_ROOT', '根茎瓜果', '/profile/upload/2026/12/28/product/2002_1.jpg', 2, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1002, 0, 'FRUIT', '时令水果', '/profile/upload/2026/12/28/category/cat_fruit.jpg', 2, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1021, 1002, 'FRUIT_SEASON', '应季鲜果', '/profile/upload/2026/12/28/product/2003_1.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1022, 1002, 'FRUIT_IMPORT', '进口精品', '/profile/upload/2026/12/28/product/2004_1.jpg', 2, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1003, 0, 'MEAT', '肉禽蛋品', '/profile/upload/2026/12/28/category/cat_meat.jpg', 3, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1031, 1003, 'MEAT_PORK', '猪牛羊肉', '/profile/upload/2026/12/28/product/2005_1.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1032, 1003, 'MEAT_EGG', '禽蛋类', '/profile/upload/2026/12/28/product/2006_1.jpg', 2, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1004, 0, 'SEAFOOD', '水产海鲜', '/profile/upload/2026/12/28/category/cat_seafood.jpg', 4, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1041, 1004, 'SEAFOOD_FRESH', '鲜活水产', '/profile/upload/2026/12/28/product/2007_1.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1005, 0, 'DAIRY', '乳品烘焙', '/profile/upload/2026/12/28/category/cat_dairy.jpg', 5, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1051, 1005, 'DAIRY_MILK', '牛奶酸奶', '/profile/upload/2026/12/28/product/2008_1.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1006, 0, 'GRAIN', '粮油调味', '/profile/upload/2026/12/28/category/cat_grain.jpg', 6, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1061, 1006, 'GRAIN_RICE', '米面粮油', '/profile/upload/2026/12/28/product/2009_1.jpg', 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);
INSERT INTO dd_product_category (id, parent_id, category_code, category_name, icon_url, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (1062, 1006, 'GRAIN_SAUCE', '厨房调味', '/profile/upload/2026/12/28/product/2010_1.jpg', 2, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 10 DAY), '08:00:00'), 0);

-- ============================================================
-- 7. 商品 SPU / 规格 / 规格值 / SKU（dd_product_spu / dd_product_spec / dd_product_spec_value / dd_product_sku / dd_product_sku_spec）
-- ============================================================
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2001, 1011, 'SPU2001', '有机上海青 300g', '当日采摘 鲜嫩脆爽 清甜无渣', '绿源农场', '上海崇明', 2, '0-4℃冷藏保存，建议2天内食用', '<p>精选崇明岛有机基地当日采摘上海青，叶片鲜嫩、茎部脆甜，适合清炒、蒜蓉、煮汤。</p><p>全程冷链配送至社区自提点，请收到后及时冷藏保存。</p>', 1, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4001, 2001, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5001, 4001, '300g/份', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5002, 4001, '500g/份', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3001, 2001, 'SKU3001', '300g/份', '690000003001', '4001:5001', '份', 300, 3, 390, 490, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3002, 2001, 'SKU3002', '500g/份', '690000003002', '4001:5002', '份', 500, 3, 590, 790, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2002, 1012, 'SPU2002', '云南水果番茄 500g', '自然成熟 沙瓤多汁 酸甜可口', '云岭鲜生', '云南元谋', 1, '阴凉通风处常温保存，避免阳光直射', '<p>云南元谋露天种植水果番茄，自然成熟后采摘，果肉沙瓤、汁水丰富，可直接生食或炒蛋。</p><p>建议常温存放，尽快食用风味更佳。</p>', 1, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4002, 2002, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5003, 4002, '500g/份', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5004, 4002, '1000g/家庭装', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3003, 2002, 'SKU3003', '500g/份', '690000003003', '4002:5003', '份', 500, 5, 990, 1290, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3004, 2002, 'SKU3004', '1000g/家庭装', '690000003004', '4002:5004', '份', 1000, 5, 1790, 2290, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2003, 1021, 'SPU2003', '山东红富士苹果 5斤装', '脆甜多汁 果香浓郁 产地直发', '烟台果园', '山东烟台', 1, '阴凉处或冰箱冷藏保存', '<p>山东烟台红富士苹果，果面红润、果肉细腻脆甜，酸甜比例适中，适合全家分享。</p><p>5斤/8斤两种规格可选，独立纸箱包装减少磕碰。</p>', 1, 1, 3, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4003, 2003, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5005, 4003, '5斤/箱', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5006, 4003, '8斤/箱', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3005, 2003, 'SKU3005', '5斤/箱', '690000003005', '4003:5005', '箱', 2500, 15, 1990, 2590, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3006, 2003, 'SKU3006', '8斤/箱', '690000003006', '4003:5006', '箱', 4000, 15, 2990, 3690, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2004, 1022, 'SPU2004', '智利车厘子 2斤装', '果径饱满 甜脆爆汁 冷链直达', '南美鲜果', '智利', 2, '0-4℃冷藏保存，食用前清洗', '<p>智利进口车厘子，果肉紧实甜脆，果香浓郁，冷链直达社区自提点。</p><p>到货后请及时冷藏，建议尽快食用。</p>', 1, 1, 4, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4004, 2004, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5007, 4004, '2斤/盒', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5008, 4004, '4斤/礼盒', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3007, 2004, 'SKU3007', '2斤/盒', '690000003007', '4004:5007', '盒', 1000, 7, 5990, 6990, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3008, 2004, 'SKU3008', '4斤/礼盒', '690000003008', '4004:5008', '盒', 2000, 7, 10990, 12990, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2005, 1031, 'SPU2005', '黑猪五花肉 500g', '肥瘦相间 肉质紧实 冷鲜配送', '山里黑猪', '浙江金华', 2, '0-4℃冷藏保存，建议24小时内烹饪', '<p>精选黑猪腹部五花肉，肥瘦分层均匀，适合红烧、回锅、烤肉等多种做法。</p><p>冷鲜分割后冷链配送，请收到后及时冷藏。</p>', 1, 1, 5, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4005, 2005, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5009, 4005, '500g/份', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5010, 4005, '1000g/份', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3009, 2005, 'SKU3009', '500g/份', '690000003009', '4005:5009', '份', 500, 3, 2890, 3390, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3010, 2005, 'SKU3010', '1000g/份', '690000003010', '4005:5010', '份', 1000, 3, 5590, 6390, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2006, 1032, 'SPU2006', '农家散养土鸡蛋 30枚', '蛋黄饱满 无腥味 农场直供', '田园牧歌', '江苏南通', 1, '阴凉处保存，冷藏更佳', '<p>农家散养土鸡蛋，蛋壳结实、蛋黄橙黄饱满，适合水煮、蒸蛋、炒菜。</p><p>30枚/盒与60枚/箱两种规格，采用防震蛋托包装。</p>', 1, 1, 6, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4006, 2006, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5011, 4006, '30枚/盒', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5012, 4006, '60枚/箱', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3011, 2006, 'SKU3011', '30枚/盒', '690000003011', '4006:5011', '盒', 1500, 30, 2590, 2990, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3012, 2006, 'SKU3012', '60枚/箱', '690000003012', '4006:5012', '箱', 3000, 30, 4890, 5590, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2007, 1041, 'SPU2007', '鲜活基围虾 500g', '鲜活直供 肉质弹嫩 清甜鲜美', '海港鲜生', '广东湛江', 2, '0-4℃冷藏保存，建议当天烹饪', '<p>湛江海域鲜活基围虾，肉质紧实弹嫩，适合白灼、蒜蓉、油焖。</p><p>按份独立包装，冷链配送保持鲜度。</p>', 1, 1, 7, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3013, 2007, 'SKU3013', '500g/份', '690000003013', 'DEFAULT', '份', 500, 2, 4590, 5290, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2008, 1051, 'SPU2008', '伊利纯牛奶 250ml×12', '浓醇奶香 优质蛋白 家庭常备', '伊利', '内蒙古呼和浩特', 1, '常温避光保存，开封后请冷藏', '<p>伊利纯牛奶 250ml 利乐包，奶香浓郁，口感顺滑，适合早餐与日常饮用。</p><p>12盒/箱与24盒/箱规格可选，整箱配送。</p>', 1, 1, 8, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4007, 2008, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5013, 4007, '12盒/箱', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5014, 4007, '24盒/箱', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3014, 2008, 'SKU3014', '12盒/箱', '690000003014', '4007:5013', '箱', 3000, 180, 3990, 4790, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3015, 2008, 'SKU3015', '24盒/箱', '690000003015', '4007:5014', '箱', 6000, 180, 7590, 8990, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2009, 1061, 'SPU2009', '五常稻花香大米 5kg', '颗粒饱满 米香浓郁 当季新米', '十月稻田', '黑龙江五常', 1, '阴凉干燥处密封保存', '<p>黑龙江五常稻花香大米，米粒细长饱满，蒸煮后米香四溢、口感软糯。</p><p>5kg/袋与10kg/袋两种规格，真空包装锁鲜。</p>', 1, 1, 9, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4008, 2009, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5015, 4008, '5kg/袋', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5016, 4008, '10kg/袋', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3016, 2009, 'SKU3016', '5kg/袋', '690000003016', '4008:5015', '袋', 5000, 365, 4990, 5990, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3017, 2009, 'SKU3017', '10kg/袋', '690000003017', '4008:5016', '袋', 10000, 365, 9590, 10990, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2010, 1062, 'SPU2010', '海天特级生抽 500ml', '豉香浓郁 鲜味十足 厨房必备', '海天', '广东佛山', 1, '常温避光保存，开封后请拧紧瓶盖', '<p>海天特级生抽，精选大豆酿造，豉香浓郁，适合凉拌、蘸食、炒菜提鲜。</p><p>500ml 单瓶与双瓶组合可选。</p>', 1, 0, 10, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4009, 2010, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5017, 4009, '500ml/瓶', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5018, 4009, '500ml×2组合', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3018, 2010, 'SKU3018', '500ml/瓶', '690000003018', '4009:5017', '瓶', 600, 540, 1290, 1590, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3019, 2010, 'SKU3019', '500ml×2组合', '690000003019', '4009:5018', '组', 1200, 540, 2390, 2890, 1, 2, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2011, 1032, 'SPU2011', '冷冻鸡翅中 500g', '急冻锁鲜 肉质细嫩 烧烤炖煮皆宜', '凤祥食品', '山东潍坊', 3, '-18℃冷冻保存', '<p>精选鸡翅中，单冻锁鲜，肉质细嫩多汁，适合可乐鸡翅、烤翅、红烧。</p><p>收到后请立即冷冻保存。</p>', 1, 0, 11, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3020, 2011, 'SKU3020', '500g/袋', '690000003020', 'DEFAULT', '袋', 500, 180, 3290, 3890, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2012, 1021, 'SPU2012', '精选香蕉 1kg', '自然熟成 软糯香甜 润肠佳品', '琼岛果园', '海南三亚', 1, '常温阴凉处存放，避免挤压', '<p>海南三亚香蕉，果肉软糯香甜，富含膳食纤维，适合全家日常食用。</p><p>当前批次库存尚未初始化，可在后台库存管理中初始化后售卖。</p>', 1, 0, 12, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3021, 2012, 'SKU3021', '1kg/份', '690000003021', 'DEFAULT', '份', 1000, 5, 890, 1090, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2013, 1022, 'SPU2013', '预售有机草莓 250g', '奶香浓郁 现摘现发 预售商品', '丹东红颜', '辽宁丹东', 2, '0-4℃冷藏保存，建议当天食用', '<p>丹东红颜有机草莓预售商品，奶香浓郁、果肉细腻，草稿状态暂不对消费者展示。</p>', 0, 0, 13, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4010, 2013, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5019, 4010, '250g/盒', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3022, 2013, 'SKU3022', '250g/盒', '690000003022', '4010:5019', '盒', 250, 3, 1290, 1590, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_spu (id, category_id, spu_code, spu_name, subtitle, brand_name, origin_place, storage_type, storage_desc, detail_content, publish_status, is_recommend, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (2014, 1022, 'SPU2014', '下架进口蓝莓 125g', '果粉完整 酸甜多汁 已下架测试', '秘鲁鲜果', '秘鲁', 2, '0-4℃冷藏保存', '<p>秘鲁进口蓝莓，果粒饱满、酸甜适口，当前为已下架状态，用于测试下架商品不展示。</p>', 2, 0, 14, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:00:00'), 0);
INSERT INTO dd_product_spec (id, spu_id, spec_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (4011, 2014, '规格', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:10:00'), 0);
INSERT INTO dd_product_spec_value (id, spec_id, value_name, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (5020, 4011, '125g/盒', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:11:00'), 0);
INSERT INTO dd_product_sku (id, spu_id, sku_code, sku_name, barcode, spec_key, unit_name, net_weight_g, shelf_life_days, sale_price_cent, market_price_cent, status, sort_order, version, create_by, update_by, create_time, update_time, is_delete)
VALUES (3023, 2014, 'SKU3023', '125g/盒', '690000003023', '4011:5020', '盒', 125, 7, 1590, 1990, 1, 1, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:20:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6001, 2001, 3001, 4001, 5001, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6002, 2001, 3002, 4001, 5002, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6003, 2002, 3003, 4002, 5003, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6004, 2002, 3004, 4002, 5004, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6005, 2003, 3005, 4003, 5005, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6006, 2003, 3006, 4003, 5006, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6007, 2004, 3007, 4004, 5007, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6008, 2004, 3008, 4004, 5008, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6009, 2005, 3009, 4005, 5009, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6010, 2005, 3010, 4005, 5010, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6011, 2006, 3011, 4006, 5011, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6012, 2006, 3012, 4006, 5012, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6013, 2008, 3014, 4007, 5013, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6014, 2008, 3015, 4007, 5014, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6015, 2009, 3016, 4008, 5015, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6016, 2009, 3017, 4008, 5016, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6017, 2010, 3018, 4009, 5017, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6018, 2010, 3019, 4009, 5018, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6019, 2013, 3022, 4010, 5019, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);
INSERT INTO dd_product_sku_spec (id, spu_id, sku_id, spec_id, spec_value_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (6020, 2014, 3023, 4011, 5020, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:21:00'), 0);

-- ============================================================
-- 8. 商品图片（dd_product_image：展示轮播图 type=1、详情图 type=2）
-- ============================================================
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7001, 2001, NULL, 1, '/profile/upload/2026/12/28/product/2001_1.jpg', '有机上海青 300g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7002, 2001, NULL, 1, '/profile/upload/2026/12/28/product/2001_2.jpg', '有机上海青 300g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7003, 2001, NULL, 2, '/profile/upload/2026/12/28/product/2001_2.jpg', '有机上海青 300g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7004, 2002, NULL, 1, '/profile/upload/2026/12/28/product/2002_1.jpg', '云南水果番茄 500g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7005, 2002, NULL, 1, '/profile/upload/2026/12/28/product/2002_2.jpg', '云南水果番茄 500g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7006, 2002, NULL, 2, '/profile/upload/2026/12/28/product/2002_2.jpg', '云南水果番茄 500g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7007, 2003, NULL, 1, '/profile/upload/2026/12/28/product/2003_1.jpg', '山东红富士苹果 5斤装 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7008, 2003, NULL, 1, '/profile/upload/2026/12/28/product/2003_2.jpg', '山东红富士苹果 5斤装 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7009, 2003, NULL, 2, '/profile/upload/2026/12/28/product/2003_2.jpg', '山东红富士苹果 5斤装 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7010, 2004, NULL, 1, '/profile/upload/2026/12/28/product/2004_1.jpg', '智利车厘子 2斤装 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7011, 2004, NULL, 1, '/profile/upload/2026/12/28/product/2004_2.jpg', '智利车厘子 2斤装 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7012, 2004, NULL, 2, '/profile/upload/2026/12/28/product/2004_2.jpg', '智利车厘子 2斤装 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7013, 2005, NULL, 1, '/profile/upload/2026/12/28/product/2005_1.jpg', '黑猪五花肉 500g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7014, 2005, NULL, 1, '/profile/upload/2026/12/28/product/2005_2.jpg', '黑猪五花肉 500g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7015, 2005, NULL, 2, '/profile/upload/2026/12/28/product/2005_2.jpg', '黑猪五花肉 500g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7016, 2006, NULL, 1, '/profile/upload/2026/12/28/product/2006_1.jpg', '农家散养土鸡蛋 30枚 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7017, 2006, NULL, 1, '/profile/upload/2026/12/28/product/2006_2.jpg', '农家散养土鸡蛋 30枚 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7018, 2006, NULL, 2, '/profile/upload/2026/12/28/product/2006_2.jpg', '农家散养土鸡蛋 30枚 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7019, 2007, NULL, 1, '/profile/upload/2026/12/28/product/2007_1.jpg', '鲜活基围虾 500g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7020, 2007, NULL, 1, '/profile/upload/2026/12/28/product/2007_2.jpg', '鲜活基围虾 500g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7021, 2007, NULL, 2, '/profile/upload/2026/12/28/product/2007_2.jpg', '鲜活基围虾 500g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7022, 2008, NULL, 1, '/profile/upload/2026/12/28/product/2008_1.jpg', '伊利纯牛奶 250ml×12 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7023, 2008, NULL, 1, '/profile/upload/2026/12/28/product/2008_2.jpg', '伊利纯牛奶 250ml×12 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7024, 2008, NULL, 2, '/profile/upload/2026/12/28/product/2008_2.jpg', '伊利纯牛奶 250ml×12 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7025, 2009, NULL, 1, '/profile/upload/2026/12/28/product/2009_1.jpg', '五常稻花香大米 5kg 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7026, 2009, NULL, 1, '/profile/upload/2026/12/28/product/2009_2.jpg', '五常稻花香大米 5kg 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7027, 2009, NULL, 2, '/profile/upload/2026/12/28/product/2009_2.jpg', '五常稻花香大米 5kg 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7028, 2010, NULL, 1, '/profile/upload/2026/12/28/product/2010_1.jpg', '海天特级生抽 500ml 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7029, 2010, NULL, 1, '/profile/upload/2026/12/28/product/2010_2.jpg', '海天特级生抽 500ml 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7030, 2010, NULL, 2, '/profile/upload/2026/12/28/product/2010_2.jpg', '海天特级生抽 500ml 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7031, 2011, NULL, 1, '/profile/upload/2026/12/28/product/2011_1.jpg', '冷冻鸡翅中 500g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7032, 2011, NULL, 1, '/profile/upload/2026/12/28/product/2011_2.jpg', '冷冻鸡翅中 500g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7033, 2011, NULL, 2, '/profile/upload/2026/12/28/product/2011_2.jpg', '冷冻鸡翅中 500g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7034, 2012, NULL, 1, '/profile/upload/2026/12/28/product/2012_1.jpg', '精选香蕉 1kg 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7035, 2012, NULL, 1, '/profile/upload/2026/12/28/product/2012_2.jpg', '精选香蕉 1kg 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7036, 2012, NULL, 2, '/profile/upload/2026/12/28/product/2012_2.jpg', '精选香蕉 1kg 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7037, 2013, NULL, 1, '/profile/upload/2026/12/28/product/2013_1.jpg', '预售有机草莓 250g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7038, 2013, NULL, 1, '/profile/upload/2026/12/28/product/2013_2.jpg', '预售有机草莓 250g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7039, 2013, NULL, 2, '/profile/upload/2026/12/28/product/2013_2.jpg', '预售有机草莓 250g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);
INSERT INTO dd_product_image (id, spu_id, sku_id, image_type, image_url, alt_text, sort_order, create_by, update_by, create_time, update_time, is_delete)
VALUES (7040, 2014, NULL, 1, '/profile/upload/2026/12/28/product/2014_1.jpg', '下架进口蓝莓 125g 主图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7041, 2014, NULL, 1, '/profile/upload/2026/12/28/product/2014_2.jpg', '下架进口蓝莓 125g 展示图', 2, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0),
       (7042, 2014, NULL, 2, '/profile/upload/2026/12/28/product/2014_2.jpg', '下架进口蓝莓 125g 详情图', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '09:30:00'), 0);

-- ============================================================
-- 9. 库存与库存流水（dd_product_stock / dd_product_stock_log）
--    流水按时间顺序计算 before/after，覆盖：初始化(1)、入库(2)、盘点(3)、下单扣减(4)、取消返还(5)、退款返还(6)
-- ============================================================
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8101, 3001, NULL, 1, 40, 0, 40, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8102, 3001, NULL, 2, 25, 40, 65, '采购入库', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), 0),
(8103, 3001, NULL, 3, -5, 65, 60, '月末盘点调整', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '10:00:00'), 0),
(8104, 3001, 9507, 4, -3, 60, 57, '订单下单扣减：DD9507', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), 0),
(8105, 3001, 9517, 4, -1, 57, 56, '订单下单扣减：DD9517', 2, 800006, 800006, TIMESTAMP(CURDATE(), '08:30:00'), TIMESTAMP(CURDATE(), '08:30:00'), 0),
(8106, 3001, 9501, 4, -2, 56, 54, '订单下单扣减：DD9501', 2, 800001, 800001, TIMESTAMP(CURDATE(), '11:30:00'), TIMESTAMP(CURDATE(), '11:30:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8107, 3002, NULL, 1, 50, 0, 50, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8108, 3002, 9511, 4, -2, 50, 48, '订单下单扣减：DD9511', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), 0),
(8109, 3002, 9511, 5, 2, 48, 50, '订单取消返还：DD9511', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:10:00'), 0),
(8110, 3002, 9505, 4, -1, 50, 49, '订单下单扣减：DD9505', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8111, 3003, NULL, 1, 60, 0, 60, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8112, 3003, NULL, 2, 20, 60, 80, '采购入库', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), 0),
(8113, 3003, 9512, 4, -2, 80, 78, '订单下单扣减：DD9512', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), 0),
(8114, 3003, 9502, 4, -1, 78, 77, '订单下单扣减：DD9502', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), 0),
(8115, 3003, 9518, 4, -1, 77, 76, '订单下单扣减：DD9518', 2, 800006, 800006, TIMESTAMP(CURDATE(), '08:55:00'), TIMESTAMP(CURDATE(), '08:55:00'), 0),
(8116, 3003, 9514, 4, -1, 76, 75, '订单下单扣减：DD9514', 2, 800004, 800004, TIMESTAMP(CURDATE(), '10:25:00'), TIMESTAMP(CURDATE(), '10:25:00'), 0),
(8117, 3003, 9512, 6, 2, 75, 77, '售后退款返还，退款单号：RF202612280001', 1, 1, 1, TIMESTAMP(CURDATE(), '11:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8118, 3004, NULL, 1, 40, 0, 40, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8119, 3004, 9513, 4, -1, 40, 39, '订单下单扣减：DD9513', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), 0),
(8120, 3004, 9506, 4, -1, 39, 38, '订单下单扣减：DD9506', 2, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8121, 3005, NULL, 1, 15, 0, 15, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8122, 3005, NULL, 3, -5, 15, 10, '盘点损耗调整', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), 0),
(8123, 3005, 9503, 4, -2, 10, 8, '订单下单扣减：DD9503', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8124, 3006, NULL, 1, 35, 0, 35, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8125, 3006, 9515, 4, -1, 35, 34, '订单下单扣减：DD9515', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), 0),
(8126, 3006, 9504, 4, -1, 34, 33, '订单下单扣减：DD9504', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8127, 3007, NULL, 1, 5, 0, 5, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8128, 3007, NULL, 3, -5, 5, 0, '盘点售罄调整', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8129, 3008, NULL, 1, 30, 0, 30, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8130, 3008, 9507, 4, -1, 30, 29, '订单下单扣减：DD9507', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8131, 3009, NULL, 1, 45, 0, 45, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8132, 3009, 9508, 4, -2, 45, 43, '订单下单扣减：DD9508', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0),
(8133, 3009, 9502, 4, -1, 43, 42, '订单下单扣减：DD9502', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8134, 3010, NULL, 1, 28, 0, 28, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8135, 3010, 9509, 4, -1, 28, 27, '订单下单扣减：DD9509', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), 0),
(8136, 3010, 9516, 4, -1, 27, 26, '订单下单扣减：DD9516', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8137, 3011, NULL, 1, 40, 0, 40, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8138, 3011, 9512, 4, -1, 40, 39, '订单下单扣减：DD9512', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), 0),
(8139, 3011, 9505, 4, -1, 39, 38, '订单下单扣减：DD9505', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), 0),
(8140, 3011, 9518, 4, -1, 38, 37, '订单下单扣减：DD9518', 2, 800006, 800006, TIMESTAMP(CURDATE(), '08:55:00'), TIMESTAMP(CURDATE(), '08:55:00'), 0),
(8141, 3011, 9512, 6, 1, 37, 38, '售后退款返还，退款单号：RF202612280001', 1, 1, 1, TIMESTAMP(CURDATE(), '11:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8142, 3013, NULL, 1, 22, 0, 22, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8143, 3013, 9511, 4, -1, 22, 21, '订单下单扣减：DD9511', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), 0),
(8144, 3013, 9511, 5, 1, 21, 22, '订单取消返还：DD9511', 2, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:10:00'), 0),
(8145, 3013, 9503, 4, -1, 22, 21, '订单下单扣减：DD9503', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8146, 3014, NULL, 1, 55, 0, 55, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8147, 3014, 9513, 4, -1, 55, 54, '订单下单扣减：DD9513', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), 0),
(8148, 3014, 9504, 4, -2, 54, 52, '订单下单扣减：DD9504', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), 0),
(8149, 3014, 9517, 4, -1, 52, 51, '订单下单扣减：DD9517', 2, 800006, 800006, TIMESTAMP(CURDATE(), '08:30:00'), TIMESTAMP(CURDATE(), '08:30:00'), 0),
(8150, 3014, 9501, 4, -1, 51, 50, '订单下单扣减：DD9501', 2, 800001, 800001, TIMESTAMP(CURDATE(), '11:30:00'), TIMESTAMP(CURDATE(), '11:30:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8151, 3015, NULL, 1, 18, 0, 18, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8152, 3015, 9510, 4, -1, 18, 17, '订单下单扣减：DD9510', 2, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8153, 3016, NULL, 1, 32, 0, 32, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8154, 3016, 9506, 4, -1, 32, 31, '订单下单扣减：DD9506', 2, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8155, 3017, NULL, 1, 16, 0, 16, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8156, 3017, 9509, 4, -1, 16, 15, '订单下单扣减：DD9509', 2, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8157, 3018, NULL, 1, 85, 0, 85, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8158, 3018, 9508, 4, -1, 85, 84, '订单下单扣减：DD9508', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0),
(8159, 3018, 9515, 4, -2, 84, 82, '订单下单扣减：DD9515', 2, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8160, 3019, NULL, 1, 45, 0, 45, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0),
(8161, 3019, 9510, 4, -1, 45, 44, '订单下单扣减：DD9510', 2, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), 0),
(8162, 3019, 9514, 4, -1, 44, 43, '订单下单扣减：DD9514', 2, 800004, 800004, TIMESTAMP(CURDATE(), '10:25:00'), TIMESTAMP(CURDATE(), '10:25:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8163, 3020, NULL, 1, 45, 0, 45, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0);
INSERT INTO dd_product_stock_log (id, sku_id, order_id, change_type, change_quantity, before_quantity, after_quantity, remark, operator_type, create_by, update_by, create_time, update_time, is_delete) VALUES
(8164, 3023, NULL, 1, 30, 0, 30, '库存初始化', 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8001, 3001, 54, 15, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8002, 3002, 49, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8003, 3003, 77, 20, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8004, 3004, 38, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8005, 3005, 8, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8006, 3006, 33, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8007, 3007, 0, 5, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8008, 3008, 29, 5, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8009, 3009, 42, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8010, 3010, 26, 8, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8011, 3011, 38, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8013, 3013, 21, 5, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8014, 3014, 50, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8015, 3015, 17, 6, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8016, 3016, 31, 8, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8017, 3017, 15, 5, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8018, 3018, 82, 20, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8019, 3019, 43, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8020, 3020, 45, 10, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_product_stock (id, sku_id, stock_quantity, warning_quantity, create_by, update_by, create_time, update_time, is_delete)
VALUES (8023, 3023, 30, 5, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);

-- ============================================================
-- 10. 轮播图（dd_banner）
-- ============================================================
INSERT INTO dd_banner (id, title, image_url, jump_type, target_id, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9941, '新鲜蔬菜 产地直采', '/profile/upload/2026/12/28/banner/banner1.jpg', 2, 1001, 1, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), 0);
INSERT INTO dd_banner (id, title, image_url, jump_type, target_id, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9942, '当季水果 甜脆多汁', '/profile/upload/2026/12/28/banner/banner2.jpg', 2, 1002, 2, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), 0);
INSERT INTO dd_banner (id, title, image_url, jump_type, target_id, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9943, '限时特惠 有机上海青', '/profile/upload/2026/12/28/banner/banner3.jpg', 1, 2001, 3, 1, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), 0);
INSERT INTO dd_banner (id, title, image_url, jump_type, target_id, sort_order, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9944, '停用轮播图（测试）', '/profile/upload/2026/12/28/banner/banner4.jpg', 0, NULL, 4, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 9 DAY), '10:00:00'), 0);

-- ============================================================
-- 11. 购物车与收藏（dd_cart_item / dd_product_favorite）
-- ============================================================
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9401, 800001, 3001, 2, 1, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9402, 800001, 3014, 1, 1, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9403, 800002, 3009, 1, 1, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9404, 800002, 3008, 1, 1, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9405, 800003, 3017, 1, 1, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9406, 800006, 3003, 2, 1, 800006, 800006, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_cart_item (id, user_id, sku_id, quantity, is_checked, create_by, update_by, create_time, update_time, is_delete)
VALUES (9407, 800006, 3012, 1, 1, 800006, 800006, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9951, 800001, 2001, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9952, 800001, 2004, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9953, 800002, 2005, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9954, 800003, 2009, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9955, 800004, 2001, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_product_favorite (id, user_id, spu_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9956, 800006, 2008, 800006, 800006, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);

-- ============================================================
-- 12. 订单与订单明细（dd_order / dd_order_item）
-- ============================================================
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9501, 'DD9501', 800001, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 3, 4770, 0, 0, 0, 0, NULL, NULL, NULL, NULL, NULL, NULL, '请挑选新鲜蔬菜', NULL, NULL, 800001, 800001, TIMESTAMP(CURDATE(), '11:30:00'), TIMESTAMP(CURDATE(), '11:30:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9502, 'DD9502', 800001, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 2, 3880, 3880, 0, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:05:00'), NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9503, 'DD9503', 800002, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 3, 8570, 8570, 0, 2, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '06:00:00'), NULL, NULL, NULL, NULL, '请放自提点冰柜', NULL, NULL, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9504, 'DD9504', 800002, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', CURDATE(), 'AB2C3D4E', 3, 10970, 10970, 0, 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:05:00'), TIMESTAMP(CURDATE(), '05:30:00'), TIMESTAMP(CURDATE(), '07:30:00'), NULL, NULL, NULL, NULL, NULL, NULL, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9505, 'DD9505', 800003, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', CURDATE(), 'EF5G6H7J', 2, 3180, 3180, 0, 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:05:00'), TIMESTAMP(CURDATE(), '06:00:00'), TIMESTAMP(CURDATE(), '08:00:00'), NULL, NULL, NULL, '有退款申请待处理，暂不可核销', NULL, NULL, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9506, 'DD9506', 800004, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', CURDATE(), 'KM8N9P2Q', 2, 6780, 6780, 0, 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:05:00'), TIMESTAMP(CURDATE(), '06:00:00'), TIMESTAMP(CURDATE(), '08:00:00'), NULL, NULL, NULL, NULL, NULL, NULL, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9507, 'DD9507', 800001, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', CURDATE(), 'RS3T4U5V', 4, 12160, 12160, 0, 4, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:05:00'), TIMESTAMP(CURDATE(), '05:30:00'), TIMESTAMP(CURDATE(), '07:30:00'), TIMESTAMP(CURDATE(), '09:10:00'), NULL, NULL, NULL, NULL, NULL, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), TIMESTAMP(CURDATE(), '09:10:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9508, 'DD9508', 800002, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'WX6Y7Z8A', 3, 7070, 7070, 0, 4, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '17:30:00'), NULL, NULL, NULL, NULL, NULL, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '17:30:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9509, 'DD9509', 800003, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'BC2D3E4F', 2, 15180, 15180, 0, 4, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:40:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:40:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), NULL, NULL, NULL, NULL, NULL, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9510, 'DD9510', 800004, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'GH5J6K7M', 2, 9980, 9980, 0, 4, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:40:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:40:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:20:00'), NULL, NULL, '已核销未评价，可测试提交评价', NULL, NULL, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:20:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9511, 'DD9511', 800001, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_SUB(CURDATE(), INTERVAL 2 DAY), NULL, 3, 5770, 0, 0, 5, 0, NULL, NULL, NULL, NULL, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:10:00'), '用户主动取消', NULL, NULL, NULL, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:10:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9512, 'DD9512', 800002, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_SUB(CURDATE(), INTERVAL 3 DAY), NULL, 3, 4570, 4570, 4570, 6, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:05:00'), NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9513, 'DD9513', 800003, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'NP2Q3R4S', 2, 5780, 5780, 5780, 6, 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:40:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:40:00'), NULL, NULL, NULL, '已收货后全额退款，不返还库存', NULL, NULL, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9514, 'DD9514', 800004, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 2, 3380, 3380, 0, 1, 1, TIMESTAMP(CURDATE(), '10:30:00'), NULL, NULL, NULL, NULL, NULL, '存在待审核退款，不可加入配送批次', NULL, NULL, 800004, 800004, TIMESTAMP(CURDATE(), '10:25:00'), TIMESTAMP(CURDATE(), '10:30:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9515, 'DD9515', 800002, 9103, '幸福里社区驿站自提点', '上海市上海市徐汇区漕溪北路100弄幸福里驿站', '王秀英', '13900002002', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'TU4V5W6X', 3, 5570, 5570, 0, 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:00:00'), NULL, NULL, NULL, '退款审核通过待执行', NULL, NULL, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9516, 'DD9516', 800003, 9101, '阳光花园东门自提点', '上海市上海市浦东新区张江路88号阳光花园东门便民店', '张建国', '13900002001', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 'YZ7A8B9C', 1, 5590, 5590, 0, 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:30:00'), NULL, NULL, NULL, '退款已拒绝，可正常核销', NULL, NULL, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:05:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9517, 'DD9517', 800006, 9102, '绿城社区生活馆自提点', '上海市上海市浦东新区碧波路456号绿城生活馆一楼', '张建国', '13900002001', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 2, 4380, 4380, 0, 1, 1, TIMESTAMP(CURDATE(), '08:35:00'), NULL, NULL, NULL, NULL, NULL, '未分配批次，可在后台创建配送批次', NULL, NULL, 800006, 800006, TIMESTAMP(CURDATE(), '08:30:00'), TIMESTAMP(CURDATE(), '08:35:00'), 0);
INSERT INTO dd_order (id, order_no, user_id, pickup_point_id, pickup_point_name, pickup_point_address, pickup_contact_name, pickup_contact_phone, pickup_date, pickup_code, total_quantity, total_amount_cent, paid_amount_cent, refund_amount_cent, order_status, pay_status, pay_time, delivery_time, receive_time, finish_time, cancel_time, cancel_reason, remark, client_request_id, request_hash, create_by, update_by, create_time, update_time, is_delete)
VALUES (9518, 'DD9518', 800006, 9102, '绿城社区生活馆自提点', '上海市上海市浦东新区碧波路456号绿城生活馆一楼', '张建国', '13900002001', DATE_ADD(CURDATE(), INTERVAL 1 DAY), NULL, 2, 3580, 3580, 0, 1, 1, TIMESTAMP(CURDATE(), '09:00:00'), NULL, NULL, NULL, NULL, NULL, '已加入待配送批次 PB202612280007', NULL, NULL, 800006, 800006, TIMESTAMP(CURDATE(), '08:55:00'), TIMESTAMP(CURDATE(), '09:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9601, 9501, 2001, 3001, '有机上海青 300g', '300g/份', '300g/份', '份', '/profile/upload/2026/12/28/product/2001_1.jpg', 390, 2, 780, 800001, 800001, TIMESTAMP(CURDATE(), '11:30:00'), TIMESTAMP(CURDATE(), '11:30:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9602, 9501, 2008, 3014, '伊利纯牛奶 250ml×12', '12盒/箱', '12盒/箱', '箱', '/profile/upload/2026/12/28/product/2008_1.jpg', 3990, 1, 3990, 800001, 800001, TIMESTAMP(CURDATE(), '11:30:00'), TIMESTAMP(CURDATE(), '11:30:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9603, 9502, 2002, 3003, '云南水果番茄 500g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2002_1.jpg', 990, 1, 990, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9604, 9502, 2005, 3009, '黑猪五花肉 500g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2005_1.jpg', 2890, 1, 2890, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:50:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9605, 9503, 2003, 3005, '山东红富士苹果 5斤装', '5斤/箱', '5斤/箱', '箱', '/profile/upload/2026/12/28/product/2003_1.jpg', 1990, 2, 3980, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9606, 9503, 2007, 3013, '鲜活基围虾 500g', '500g/份', '默认', '份', '/profile/upload/2026/12/28/product/2007_1.jpg', 4590, 1, 4590, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:50:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9607, 9504, 2003, 3006, '山东红富士苹果 5斤装', '8斤/箱', '8斤/箱', '箱', '/profile/upload/2026/12/28/product/2003_1.jpg', 2990, 1, 2990, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9608, 9504, 2008, 3014, '伊利纯牛奶 250ml×12', '12盒/箱', '12盒/箱', '箱', '/profile/upload/2026/12/28/product/2008_1.jpg', 3990, 2, 7980, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9609, 9505, 2001, 3002, '有机上海青 300g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2001_1.jpg', 590, 1, 590, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9610, 9505, 2006, 3011, '农家散养土鸡蛋 30枚', '30枚/盒', '30枚/盒', '盒', '/profile/upload/2026/12/28/product/2006_1.jpg', 2590, 1, 2590, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '20:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9611, 9506, 2002, 3004, '云南水果番茄 500g', '1000g/家庭装', '1000g/家庭装', '份', '/profile/upload/2026/12/28/product/2002_1.jpg', 1790, 1, 1790, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9612, 9506, 2009, 3016, '五常稻花香大米 5kg', '5kg/袋', '5kg/袋', '袋', '/profile/upload/2026/12/28/product/2009_1.jpg', 4990, 1, 4990, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9613, 9507, 2001, 3001, '有机上海青 300g', '300g/份', '300g/份', '份', '/profile/upload/2026/12/28/product/2001_1.jpg', 390, 3, 1170, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9614, 9507, 2004, 3008, '智利车厘子 2斤装', '4斤/礼盒', '4斤/礼盒', '盒', '/profile/upload/2026/12/28/product/2004_1.jpg', 10990, 1, 10990, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '08:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9615, 9508, 2005, 3009, '黑猪五花肉 500g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2005_1.jpg', 2890, 2, 5780, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9616, 9508, 2010, 3018, '海天特级生抽 500ml', '500ml/瓶', '500ml/瓶', '瓶', '/profile/upload/2026/12/28/product/2010_1.jpg', 1290, 1, 1290, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9617, 9509, 2005, 3010, '黑猪五花肉 500g', '1000g/份', '1000g/份', '份', '/profile/upload/2026/12/28/product/2005_1.jpg', 5590, 1, 5590, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9618, 9509, 2009, 3017, '五常稻花香大米 5kg', '10kg/袋', '10kg/袋', '袋', '/profile/upload/2026/12/28/product/2009_1.jpg', 9590, 1, 9590, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '11:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9619, 9510, 2008, 3015, '伊利纯牛奶 250ml×12', '24盒/箱', '24盒/箱', '箱', '/profile/upload/2026/12/28/product/2008_1.jpg', 7590, 1, 7590, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9620, 9510, 2010, 3019, '海天特级生抽 500ml', '500ml×2组合', '500ml×2组合', '组', '/profile/upload/2026/12/28/product/2010_1.jpg', 2390, 1, 2390, 800004, 800004, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9621, 9511, 2001, 3002, '有机上海青 300g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2001_1.jpg', 590, 2, 1180, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9622, 9511, 2007, 3013, '鲜活基围虾 500g', '500g/份', '默认', '份', '/profile/upload/2026/12/28/product/2007_1.jpg', 4590, 1, 4590, 800001, 800001, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '15:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9623, 9512, 2002, 3003, '云南水果番茄 500g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2002_1.jpg', 990, 2, 1980, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9624, 9512, 2006, 3011, '农家散养土鸡蛋 30枚', '30枚/盒', '30枚/盒', '盒', '/profile/upload/2026/12/28/product/2006_1.jpg', 2590, 1, 2590, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '09:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9625, 9513, 2002, 3004, '云南水果番茄 500g', '1000g/家庭装', '1000g/家庭装', '份', '/profile/upload/2026/12/28/product/2002_1.jpg', 1790, 1, 1790, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9626, 9513, 2008, 3014, '伊利纯牛奶 250ml×12', '12盒/箱', '12盒/箱', '箱', '/profile/upload/2026/12/28/product/2008_1.jpg', 3990, 1, 3990, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '09:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9627, 9514, 2002, 3003, '云南水果番茄 500g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2002_1.jpg', 990, 1, 990, 800004, 800004, TIMESTAMP(CURDATE(), '10:25:00'), TIMESTAMP(CURDATE(), '10:25:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9628, 9514, 2010, 3019, '海天特级生抽 500ml', '500ml×2组合', '500ml×2组合', '组', '/profile/upload/2026/12/28/product/2010_1.jpg', 2390, 1, 2390, 800004, 800004, TIMESTAMP(CURDATE(), '10:25:00'), TIMESTAMP(CURDATE(), '10:25:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9629, 9515, 2003, 3006, '山东红富士苹果 5斤装', '8斤/箱', '8斤/箱', '箱', '/profile/upload/2026/12/28/product/2003_1.jpg', 2990, 1, 2990, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9630, 9515, 2010, 3018, '海天特级生抽 500ml', '500ml/瓶', '500ml/瓶', '瓶', '/profile/upload/2026/12/28/product/2010_1.jpg', 1290, 2, 2580, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '14:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9631, 9516, 2005, 3010, '黑猪五花肉 500g', '1000g/份', '1000g/份', '份', '/profile/upload/2026/12/28/product/2005_1.jpg', 5590, 1, 5590, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '15:00:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9632, 9517, 2001, 3001, '有机上海青 300g', '300g/份', '300g/份', '份', '/profile/upload/2026/12/28/product/2001_1.jpg', 390, 1, 390, 800006, 800006, TIMESTAMP(CURDATE(), '08:30:00'), TIMESTAMP(CURDATE(), '08:30:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9633, 9517, 2008, 3014, '伊利纯牛奶 250ml×12', '12盒/箱', '12盒/箱', '箱', '/profile/upload/2026/12/28/product/2008_1.jpg', 3990, 1, 3990, 800006, 800006, TIMESTAMP(CURDATE(), '08:30:00'), TIMESTAMP(CURDATE(), '08:30:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9634, 9518, 2002, 3003, '云南水果番茄 500g', '500g/份', '500g/份', '份', '/profile/upload/2026/12/28/product/2002_1.jpg', 990, 1, 990, 800006, 800006, TIMESTAMP(CURDATE(), '08:55:00'), TIMESTAMP(CURDATE(), '08:55:00'), 0);
INSERT INTO dd_order_item (id, order_id, spu_id, sku_id, spu_name, sku_name, spec_text, unit_name, image_url, unit_price_cent, quantity, amount_cent, create_by, update_by, create_time, update_time, is_delete)
VALUES (9635, 9518, 2006, 3011, '农家散养土鸡蛋 30枚', '30枚/盒', '30枚/盒', '盒', '/profile/upload/2026/12/28/product/2006_1.jpg', 2590, 1, 2590, 800006, 800006, TIMESTAMP(CURDATE(), '08:55:00'), TIMESTAMP(CURDATE(), '08:55:00'), 0);

-- ============================================================
-- 13. 配送批次与批次订单关联（dd_delivery_batch / dd_delivery_batch_order）
-- ============================================================
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9701, 'PB202612280001', 9101, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 1, TIMESTAMP(CURDATE(), '06:00:00'), NULL, NULL, '阳光花园东里社区早班配送', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '20:00:00'), TIMESTAMP(CURDATE(), '06:00:00'), 0);
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9702, 'PB202612280002', 9101, CURDATE(), 2, TIMESTAMP(CURDATE(), '05:30:00'), TIMESTAMP(CURDATE(), '07:30:00'), 9001, '今日早班批次', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '21:00:00'), TIMESTAMP(CURDATE(), '07:30:00'), 0);
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9703, 'PB202612280003', 9103, CURDATE(), 2, TIMESTAMP(CURDATE(), '06:00:00'), TIMESTAMP(CURDATE(), '08:00:00'), 9002, '幸福里社区今日批次', 1, 1, TIMESTAMP(CURDATE(), '05:00:00'), TIMESTAMP(CURDATE(), '08:00:00'), 0);
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9704, 'PB202612280004', 9101, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:30:00'), 9001, '昨日批次', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:30:00'), 0);
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9705, 'PB202612280005', 9103, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:40:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:40:00'), 9002, '昨日批次（含已完成/已退款订单）', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '07:40:00'), 0);
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9706, 'PB202612280006', 9103, DATE_SUB(CURDATE(), INTERVAL 1 DAY), 2, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '05:50:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:00:00'), 9002, '昨日批次（含待执行退款订单）', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '08:00:00'), 0);
INSERT INTO dd_delivery_batch (id, batch_no, pickup_point_id, pickup_date, status, dispatch_time, receive_time, receive_leader_id, remark, create_by, update_by, create_time, update_time, is_delete)
VALUES (9707, 'PB202612280007', 9102, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 0, NULL, NULL, NULL, '待发货批次，可在后台确认发货', 1, 1, TIMESTAMP(CURDATE(), '09:30:00'), TIMESTAMP(CURDATE(), '09:30:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9801, 9701, 9503, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '20:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '20:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9802, 9702, 9504, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '21:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '21:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9803, 9702, 9507, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '21:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '21:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9804, 9703, 9505, 1, 1, TIMESTAMP(CURDATE(), '05:00:00'), TIMESTAMP(CURDATE(), '05:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9805, 9703, 9506, 1, 1, TIMESTAMP(CURDATE(), '05:00:00'), TIMESTAMP(CURDATE(), '05:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9806, 9704, 9508, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9807, 9704, 9516, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:00:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9808, 9705, 9509, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9809, 9705, 9510, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9810, 9705, 9513, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:10:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9811, 9706, 9515, 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '21:20:00'), 0);
INSERT INTO dd_delivery_batch_order (id, batch_id, order_id, create_by, update_by, create_time, update_time, is_delete)
VALUES (9812, 9707, 9518, 1, 1, TIMESTAMP(CURDATE(), '09:30:00'), TIMESTAMP(CURDATE(), '09:30:00'), 0);

-- ============================================================
-- 14. 配送异常反馈（dd_delivery_feedback）
-- ============================================================
INSERT INTO dd_delivery_feedback (id, batch_id, pickup_point_id, leader_id, sku_id, feedback_type, quantity, content, create_by, update_by, create_time, update_time, is_delete)
VALUES (9901, 9701, 9101, 9001, 3005, 1, 1, '配送箱内少一袋苹果，已拍照留存，请平台核实补发', 1, 1, TIMESTAMP(CURDATE(), '06:30:00'), TIMESTAMP(CURDATE(), '06:30:00'), 0);
INSERT INTO dd_delivery_feedback (id, batch_id, pickup_point_id, leader_id, sku_id, feedback_type, quantity, content, create_by, update_by, create_time, update_time, is_delete)
VALUES (9902, 9701, 9101, 9001, 3013, 2, 1, '基围虾包装袋破损漏水，建议折价处理', 1, 1, TIMESTAMP(CURDATE(), '06:35:00'), TIMESTAMP(CURDATE(), '06:35:00'), 0);
INSERT INTO dd_delivery_feedback (id, batch_id, pickup_point_id, leader_id, sku_id, feedback_type, quantity, content, create_by, update_by, create_time, update_time, is_delete)
VALUES (9903, 9702, 9101, 9001, 3014, 3, NULL, '到货时间比预计晚30分钟，已与消费者沟通', 1, 1, TIMESTAMP(CURDATE(), '07:50:00'), TIMESTAMP(CURDATE(), '07:50:00'), 0);

-- ============================================================
-- 15. 提货核销记录（dd_pickup_verify_log）
-- ============================================================
INSERT INTO dd_pickup_verify_log (id, order_id, pickup_point_id, leader_id, pickup_code, verify_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9911, 9507, 9101, 9001, 'RS3T4U5V', TIMESTAMP(CURDATE(), '09:10:00'), 1, 1, TIMESTAMP(CURDATE(), '09:10:00'), TIMESTAMP(CURDATE(), '09:10:00'), 0);
INSERT INTO dd_pickup_verify_log (id, order_id, pickup_point_id, leader_id, pickup_code, verify_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9912, 9508, 9101, 9001, 'WX6Y7Z8A', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '17:30:00'), 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '17:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '17:30:00'), 0);
INSERT INTO dd_pickup_verify_log (id, order_id, pickup_point_id, leader_id, pickup_code, verify_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9913, 9509, 9103, 9002, 'BC2D3E4F', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:00:00'), 0);
INSERT INTO dd_pickup_verify_log (id, order_id, pickup_point_id, leader_id, pickup_code, verify_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9914, 9510, 9103, 9002, 'GH5J6K7M', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:20:00'), 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:20:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:20:00'), 0);

-- ============================================================
-- 16. 售后退款申请（dd_refund，image_urls 为凭证相对路径 JSON 数组）
-- ============================================================
INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9921, 'RF202612280001', 9512, 800002, 4570, '商品破损', '收到番茄有挤压破损，申请整单退款', '["refund-proof/800002/proof_damage_001.jpg"]', 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '14:00:00'), '审核通过，同意退款', TIMESTAMP(CURDATE(), '11:00:00'), 800002, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);
INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9922, 'RF202612280002', 9505, 800003, 3180, '商品质量问题', '上海青部分发黄，影响食用', '["refund-proof/800003/proof_quality_001.jpg"]', 0, NULL, NULL, NULL, NULL, 800003, 800003, TIMESTAMP(CURDATE(), '08:30:00'), TIMESTAMP(CURDATE(), '08:30:00'), 0);
INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9923, 'RF202612280003', 9515, 800002, 5570, '商品缺货', '土鸡蛋缺货未送达，申请退款', '["refund-proof/800002/proof_shortage_001.jpg"]', 1, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00'), '审核通过，待执行模拟退款', NULL, 800002, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '10:00:00'), 0);
INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9924, 'RF202612280004', 9516, 800003, 5590, '不再需要', '临时不需要了', NULL, 2, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '11:00:00'), '商品已到货且无质量问题，不符合退款条件', NULL, 800003, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '09:30:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '11:00:00'), 0);
INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9925, 'RF202612280005', 9513, 800003, 5780, '商品破损', '牛奶箱体破损渗漏', '["refund-proof/800003/proof_damage_002.jpg"]', 3, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '10:00:00'), '审核通过，同意退款', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '12:00:00'), 800003, 1, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '09:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '12:00:00'), 0);
INSERT INTO dd_refund (id, refund_no, order_id, user_id, refund_amount_cent, reason, description, image_urls, status, audit_by, audit_time, audit_remark, refund_time, create_by, update_by, create_time, update_time, is_delete)
VALUES (9926, 'RF202612280006', 9514, 800004, 3380, '商品破损', '牛奶箱体破损', '["refund-proof/800004/proof_damage_001.jpg"]', 0, NULL, NULL, NULL, NULL, 800004, 800004, TIMESTAMP(CURDATE(), '11:00:00'), TIMESTAMP(CURDATE(), '11:00:00'), 0);

-- ============================================================
-- 17. 商品评价（dd_product_review，含 1 条后台隐藏评价）
-- ============================================================
INSERT INTO dd_product_review (id, order_item_id, user_id, spu_id, sku_id, score, content, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9931, 9614, 800001, 2004, 3008, 5, '车厘子很新鲜，个头大，甜脆爆汁，孩子很喜欢，下次还会回购！', 1, 800001, 800001, TIMESTAMP(CURDATE(), '09:30:00'), TIMESTAMP(CURDATE(), '09:30:00'), 0);
INSERT INTO dd_product_review (id, order_item_id, user_id, spu_id, sku_id, score, content, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9932, 9615, 800002, 2005, 3009, 4, '五花肉肥瘦相间，做红烧肉很香，包装也很干净。', 1, 800002, 800002, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:10:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:10:00'), 0);
INSERT INTO dd_product_review (id, order_item_id, user_id, spu_id, sku_id, score, content, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9933, 9617, 800003, 2005, 3010, 2, '这次肥肉偏多，体验一般（后台已隐藏，仅我的评价可见）。', 0, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:00:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:00:00'), 0);
INSERT INTO dd_product_review (id, order_item_id, user_id, spu_id, sku_id, score, content, status, create_by, update_by, create_time, update_time, is_delete)
VALUES (9934, 9618, 800003, 2009, 3017, 5, '大米颗粒饱满，煮饭很香，性价比高。', 1, 800003, 800003, TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:05:00'), TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '19:05:00'), 0);

-- ============================================================
-- 18. 商城公告（sys_notice，notice_type=3 商城公告；消费者端仅展示 status=0 正常公告）
-- ============================================================
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark)
VALUES (20, '多多买菜社区团购服务升级公告', '3', '<p>亲爱的邻居们：</p><p>多多买菜社区团购服务现已全面升级，支持线上下单、次日到自提点自提，新鲜蔬果、肉禽蛋品、粮油调味一站购齐。</p><p>感谢大家的支持与信任，我们将持续为大家提供新鲜、实惠、便捷的社区购物体验。</p>', '0', 'admin', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), '', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '09:00:00'), '测试商城公告');
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark)
VALUES (21, '生鲜商品售后规则说明', '3', '<p>为保障消费者权益，生鲜商品支持在订单支付后按规则申请整单全额退款：</p><p>1. 商品破损、缺货或质量问题请在提货后及时申请售后并上传凭证；</p><p>2. 平台审核通过后将执行模拟退款；</p><p>3. 已分配配送批次但未确认收货的订单需等待自提点确认收货后执行退款。</p>', '0', 'admin', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), '', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '10:00:00'), '测试商城公告');
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark)
VALUES (22, '自提点营业时间调整通知', '3', '<p>因冬季作息调整，部分自提点营业时间调整为 07:00-21:00，请各位邻居合理安排提货时间。</p><p>如需帮助，请联系所属自提点团长或平台客服。</p>', '0', 'admin', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '11:00:00'), '', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '11:00:00'), '测试商城公告');
INSERT INTO sys_notice (notice_id, notice_title, notice_type, notice_content, status, create_by, create_time, update_by, update_time, remark)
VALUES (23, '已关闭测试公告（消费者端不展示）', '3', '<p>该公告已关闭，用于验证消费者端仅展示正常状态的商城公告。</p>', '1', 'admin', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), '', TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '12:00:00'), '测试商城公告');

COMMIT;

-- ============================================================
-- 导入后核对（可手动执行）：
-- SELECT COUNT(1) AS category_count FROM dd_product_category WHERE id BETWEEN 1001 AND 1062;
-- SELECT COUNT(1) AS spu_count FROM dd_product_spu WHERE id BETWEEN 2001 AND 2014;
-- SELECT COUNT(1) AS sku_count FROM dd_product_sku WHERE id BETWEEN 3001 AND 3023;
-- SELECT COUNT(1) AS order_count FROM dd_order WHERE id BETWEEN 9501 AND 9518;
-- SELECT COUNT(1) AS stock_warning FROM dd_product_stock WHERE stock_quantity > 0 AND stock_quantity <= warning_quantity;
-- SELECT COUNT(1) AS stock_out FROM dd_product_stock WHERE stock_quantity <= 0;
-- SELECT COUNT(1) AS pending_refund FROM dd_refund WHERE status = 0 AND is_delete = 0;
-- SELECT COUNT(1) AS pending_application FROM dd_leader_application WHERE audit_status = 0 AND is_delete = 0;
-- ============================================================
