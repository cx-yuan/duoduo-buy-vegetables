-- ============================================================
-- 补充/修正测试数据中 16 个商品分类的图标（含全部二级分类）
-- 适用：已导入旧版 ddmc_business_test_data.sql，只想更新分类图标、不重跑整套测试数据时使用
-- 目标库：ddmc；图片文件需已位于 D:/jsj/uploadPath/upload/2026/12/28/...（由测试数据脚本下载）
-- ============================================================
USE `ddmc`;

UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/category/cat_veg.jpg' WHERE id = 1001 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/category/cat_fruit.jpg' WHERE id = 1002 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/category/cat_meat.jpg' WHERE id = 1003 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/category/cat_seafood.jpg' WHERE id = 1004 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/category/cat_dairy.jpg' WHERE id = 1005 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/category/cat_grain.jpg' WHERE id = 1006 AND is_delete = 0;

UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2001_1.jpg' WHERE id = 1011 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2002_1.jpg' WHERE id = 1012 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2003_1.jpg' WHERE id = 1021 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2004_1.jpg' WHERE id = 1022 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2005_1.jpg' WHERE id = 1031 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2006_1.jpg' WHERE id = 1032 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2007_1.jpg' WHERE id = 1041 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2008_1.jpg' WHERE id = 1051 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2009_1.jpg' WHERE id = 1061 AND is_delete = 0;
UPDATE dd_product_category SET icon_url = '/profile/upload/2026/12/28/product/2010_1.jpg' WHERE id = 1062 AND is_delete = 0;

-- 核对：16 行均应有 icon_url
-- SELECT id, category_name, icon_url FROM dd_product_category WHERE id BETWEEN 1001 AND 1062 ORDER BY id;
