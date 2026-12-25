-- 商品中心表结构

-- 商品分类
CREATE TABLE `dd_product_category` (
    `id` BIGINT NOT NULL COMMENT '分类ID（雪花ID）',
    `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父分类ID，0为根分类',
    `category_code` VARCHAR(64) NOT NULL COMMENT '分类编码',
    `category_name` VARCHAR(64) NOT NULL COMMENT '分类名称',
    `icon_url` VARCHAR(512) DEFAULT NULL COMMENT '分类图标路径',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dd_category_code` (`category_code`),
    UNIQUE KEY `uk_dd_category_parent_name` (`parent_id`, `category_name`),
    KEY `idx_dd_category_tree` (`parent_id`, `is_delete`, `status`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品分类表';

-- 商品SPU
CREATE TABLE `dd_product_spu` (
    `id` BIGINT NOT NULL COMMENT 'SPUID（雪花ID）',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `spu_code` VARCHAR(64) NOT NULL COMMENT 'SPU编码',
    `spu_name` VARCHAR(128) NOT NULL COMMENT '商品名称',
    `subtitle` VARCHAR(255) DEFAULT NULL COMMENT '商品副标题',
    `brand_name` VARCHAR(100) DEFAULT NULL COMMENT '品牌名称',
    `origin_place` VARCHAR(128) DEFAULT NULL COMMENT '商品产地',
    `storage_type` TINYINT NOT NULL DEFAULT 0 COMMENT '储存类型：0未指定，1常温，2冷藏，3冷冻',
    `storage_desc` VARCHAR(255) DEFAULT NULL COMMENT '储存说明',
    `detail_content` MEDIUMTEXT COMMENT '商品详情',
    `publish_status` TINYINT NOT NULL DEFAULT 0 COMMENT '发布状态：0草稿，1已上架，2已下架',
    `is_recommend` TINYINT NOT NULL DEFAULT 0 COMMENT '是否推荐：0否，1是',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dd_spu_code` (`spu_code`),
    KEY `idx_dd_spu_category_list` (`category_id`, `is_delete`, `publish_status`, `sort_order`, `id`),
    KEY `idx_dd_spu_recommend` (`is_delete`, `publish_status`, `is_recommend`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品SPU表';

-- 商品SKU
CREATE TABLE `dd_product_sku` (
    `id` BIGINT NOT NULL COMMENT 'SKUID（雪花ID）',
    `spu_id` BIGINT NOT NULL COMMENT '所属SPUID',
    `sku_code` VARCHAR(64) NOT NULL COMMENT 'SKU编码',
    `sku_name` VARCHAR(128) NOT NULL COMMENT 'SKU名称',
    `barcode` VARCHAR(64) DEFAULT NULL COMMENT '商品条码',
    `spec_key` VARCHAR(512) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'DEFAULT' COMMENT '规格组合键',
    `unit_name` VARCHAR(16) NOT NULL COMMENT '销售单位',
    `net_weight_g` INT DEFAULT NULL COMMENT '净重（克）',
    `shelf_life_days` SMALLINT DEFAULT NULL COMMENT '保质期（天）',
    `sale_price_cent` BIGINT NOT NULL COMMENT '目录售价（分）',
    `market_price_cent` BIGINT DEFAULT NULL COMMENT '参考价（分）',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0停用，1启用',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `version` INT NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dd_sku_code` (`sku_code`),
    UNIQUE KEY `uk_dd_sku_barcode` (`barcode`),
    UNIQUE KEY `uk_dd_sku_spec_key` (`spu_id`, `spec_key`),
    KEY `idx_dd_sku_spu_list` (`spu_id`, `is_delete`, `status`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品SKU表';

-- 商品规格
CREATE TABLE `dd_product_spec` (
    `id` BIGINT NOT NULL COMMENT '规格ID（雪花ID）',
    `spu_id` BIGINT NOT NULL COMMENT '所属SPUID',
    `spec_name` VARCHAR(64) NOT NULL COMMENT '规格名称',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dd_spec_spu_name` (`spu_id`, `spec_name`),
    KEY `idx_dd_spec_spu_list` (`spu_id`, `is_delete`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品销售规格表';

-- 商品规格值
CREATE TABLE `dd_product_spec_value` (
    `id` BIGINT NOT NULL COMMENT '规格值ID（雪花ID）',
    `spec_id` BIGINT NOT NULL COMMENT '所属规格ID',
    `value_name` VARCHAR(64) NOT NULL COMMENT '规格值名称',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dd_spec_value_name` (`spec_id`, `value_name`),
    KEY `idx_dd_spec_value_list` (`spec_id`, `is_delete`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品销售规格值表';

-- SKU与规格值关联
CREATE TABLE `dd_product_sku_spec` (
    `id` BIGINT NOT NULL COMMENT '关联记录ID（雪花ID）',
    `spu_id` BIGINT NOT NULL COMMENT '所属SPUID',
    `sku_id` BIGINT NOT NULL COMMENT 'SKUID',
    `spec_id` BIGINT NOT NULL COMMENT '规格ID',
    `spec_value_id` BIGINT NOT NULL COMMENT '规格值ID',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dd_sku_spec_one_value` (`sku_id`, `spec_id`),
    KEY `idx_dd_sku_spec_spu_sku` (`spu_id`, `sku_id`),
    KEY `idx_dd_sku_spec_spu_spec` (`spu_id`, `spec_id`),
    KEY `idx_dd_sku_spec_spec_value` (`spec_id`, `spec_value_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='SKU销售规格值关联表';

-- 商品图片
CREATE TABLE `dd_product_image` (
    `id` BIGINT NOT NULL COMMENT '图片ID（雪花ID）',
    `spu_id` BIGINT NOT NULL COMMENT '所属SPUID',
    `sku_id` BIGINT DEFAULT NULL COMMENT '所属SKUID，NULL表示SPU公共图片',
    `image_type` TINYINT NOT NULL DEFAULT 1 COMMENT '图片类型：1展示轮播图，2详情图',
    `image_url` VARCHAR(512) NOT NULL COMMENT '图片路径',
    `alt_text` VARCHAR(128) DEFAULT NULL COMMENT '图片描述',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    `update_time` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0未删除，1已删除',
    PRIMARY KEY (`id`),
    KEY `idx_dd_image_spu_sku_list` (`spu_id`, `sku_id`, `is_delete`, `image_type`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品图片表';
