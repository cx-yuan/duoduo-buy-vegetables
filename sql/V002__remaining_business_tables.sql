-- 库存管理
CREATE TABLE `dd_product_stock` (
    `id` BIGINT NOT NULL COMMENT '库存ID',
    `sku_id` BIGINT NOT NULL COMMENT '商品SKU ID',
    `stock_quantity` INT NOT NULL DEFAULT 0 COMMENT '当前可售库存数量',
    `warning_quantity` INT NOT NULL DEFAULT 0 COMMENT '库存预警数量',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_stock_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品库存表';

CREATE TABLE `dd_product_stock_log` (
    `id` BIGINT NOT NULL COMMENT '库存流水ID',
    `sku_id` BIGINT NOT NULL COMMENT '商品SKU ID',
    `order_id` BIGINT DEFAULT NULL COMMENT '关联订单ID',
    `change_type` TINYINT NOT NULL COMMENT '变动类型：1初始化，2入库，3盘点调整，4下单扣减，5取消返还，6退款返还',
    `change_quantity` INT NOT NULL COMMENT '变动数量，增加为正数，减少为负数',
    `before_quantity` INT NOT NULL COMMENT '变动前库存',
    `after_quantity` INT NOT NULL COMMENT '变动后库存',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '变动原因',
    `create_by` BIGINT DEFAULT NULL COMMENT '操作人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    KEY `idx_stock_log_sku` (`sku_id`, `create_time`),
    KEY `idx_stock_log_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存变动流水表';

-- 团长与自提点
CREATE TABLE `dd_leader` (
    `id` BIGINT NOT NULL COMMENT '团长ID',
    `user_id` BIGINT NOT NULL COMMENT '后台系统用户ID，关联sys_user',
    `leader_name` VARCHAR(64) NOT NULL COMMENT '团长姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_leader_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区团长表';

CREATE TABLE `dd_pickup_point` (
    `id` BIGINT NOT NULL COMMENT '自提点ID',
    `leader_id` BIGINT NOT NULL COMMENT '团长ID',
    `point_code` VARCHAR(64) NOT NULL COMMENT '自提点编码',
    `point_name` VARCHAR(128) NOT NULL COMMENT '自提点名称',
    `province` VARCHAR(64) NOT NULL COMMENT '省份',
    `city` VARCHAR(64) NOT NULL COMMENT '城市',
    `district` VARCHAR(64) NOT NULL COMMENT '区县',
    `address` VARCHAR(255) NOT NULL COMMENT '详细地址',
    `contact_name` VARCHAR(64) NOT NULL COMMENT '联系人',
    `contact_phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `business_hours` VARCHAR(128) DEFAULT NULL COMMENT '营业时间',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_pickup_point_code` (`point_code`),
    KEY `idx_pickup_point_leader` (`leader_id`),
    KEY `idx_pickup_point_area` (`province`, `city`, `district`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='社区自提点表';

CREATE TABLE `dd_leader_application` (
    `id` BIGINT NOT NULL COMMENT '申请ID',
    `user_id` BIGINT NOT NULL COMMENT '申请人移动端用户ID',
    `applicant_name` VARCHAR(64) NOT NULL COMMENT '申请人姓名',
    `phone` VARCHAR(20) NOT NULL COMMENT '联系电话',
    `point_name` VARCHAR(128) NOT NULL COMMENT '拟经营自提点名称',
    `province` VARCHAR(64) NOT NULL COMMENT '省份',
    `city` VARCHAR(64) NOT NULL COMMENT '城市',
    `district` VARCHAR(64) NOT NULL COMMENT '区县',
    `address` VARCHAR(255) NOT NULL COMMENT '拟经营自提点详细地址',
    `apply_remark` VARCHAR(500) DEFAULT NULL COMMENT '申请说明',
    `audit_status` TINYINT NOT NULL DEFAULT 0 COMMENT '审核状态：0待审核，1通过，2拒绝',
    `audit_by` BIGINT DEFAULT NULL COMMENT '审核人后台用户ID',
    `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
    `audit_remark` VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
    `leader_id` BIGINT DEFAULT NULL COMMENT '审核通过后配置的团长ID',
    `pickup_point_id` BIGINT DEFAULT NULL COMMENT '审核通过后配置的自提点ID',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    KEY `idx_leader_application_user` (`user_id`, `audit_status`),
    KEY `idx_leader_application_status` (`audit_status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='团长入驻申请表';

CREATE TABLE `dd_user_pickup_point` (
    `id` BIGINT NOT NULL COMMENT '记录ID',
    `user_id` BIGINT NOT NULL COMMENT '移动端用户ID',
    `pickup_point_id` BIGINT NOT NULL COMMENT '用户当前选择的常用自提点ID',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_pickup_point_user` (`user_id`),
    KEY `idx_user_pickup_point_point` (`pickup_point_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户常用自提点表';

-- 购物车与订单
CREATE TABLE `dd_cart_item` (
    `id` BIGINT NOT NULL COMMENT '购物车明细ID',
    `user_id` BIGINT NOT NULL COMMENT '移动端用户ID',
    `sku_id` BIGINT NOT NULL COMMENT '商品SKU ID',
    `quantity` INT NOT NULL DEFAULT 1 COMMENT '购买数量',
    `is_checked` TINYINT NOT NULL DEFAULT 1 COMMENT '是否勾选：0否，1是',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_cart_user_sku` (`user_id`, `sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车明细表';

CREATE TABLE `dd_order` (
    `id` BIGINT NOT NULL COMMENT '订单ID',
    `order_no` VARCHAR(64) NOT NULL COMMENT '订单编号',
    `user_id` BIGINT NOT NULL COMMENT '下单用户ID',
    `pickup_point_id` BIGINT NOT NULL COMMENT '自提点ID',
    `pickup_point_name` VARCHAR(128) NOT NULL COMMENT '自提点名称快照',
    `pickup_point_address` VARCHAR(512) NOT NULL COMMENT '自提点完整地址快照',
    `pickup_contact_name` VARCHAR(64) NOT NULL COMMENT '自提点联系人快照',
    `pickup_contact_phone` VARCHAR(20) NOT NULL COMMENT '自提点联系电话快照',
    `pickup_date` DATE NOT NULL COMMENT '预计提货日期',
    `pickup_code` VARCHAR(32) DEFAULT NULL COMMENT '提货码',
    `total_quantity` INT NOT NULL COMMENT '商品总件数',
    `total_amount_cent` BIGINT NOT NULL COMMENT '订单总金额（分）',
    `paid_amount_cent` BIGINT NOT NULL DEFAULT 0 COMMENT '实际支付金额（分）',
    `refund_amount_cent` BIGINT NOT NULL DEFAULT 0 COMMENT '已退款金额（分）',
    `order_status` TINYINT NOT NULL DEFAULT 0 COMMENT '订单状态：0待支付，1待配送，2配送中，3待自提，4已完成，5已取消，6已退款',
    `pay_status` TINYINT NOT NULL DEFAULT 0 COMMENT '支付状态：0未支付，1已支付，2已退款',
    `pay_time` DATETIME DEFAULT NULL COMMENT '支付时间',
    `delivery_time` DATETIME DEFAULT NULL COMMENT '发货时间',
    `receive_time` DATETIME DEFAULT NULL COMMENT '自提点收货时间',
    `finish_time` DATETIME DEFAULT NULL COMMENT '完成时间',
    `cancel_time` DATETIME DEFAULT NULL COMMENT '取消时间',
    `cancel_reason` VARCHAR(255) DEFAULT NULL COMMENT '取消原因',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '订单备注',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    UNIQUE KEY `uk_order_pickup_code` (`pickup_code`),
    KEY `idx_order_user` (`user_id`, `order_status`, `create_time`),
    KEY `idx_order_pickup` (`pickup_point_id`, `pickup_date`, `order_status`),
    KEY `idx_order_status_date` (`order_status`, `pickup_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

CREATE TABLE `dd_order_item` (
    `id` BIGINT NOT NULL COMMENT '订单明细ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `spu_id` BIGINT NOT NULL COMMENT '商品SPU ID',
    `sku_id` BIGINT NOT NULL COMMENT '商品SKU ID',
    `spu_name` VARCHAR(128) NOT NULL COMMENT '商品名称快照',
    `sku_name` VARCHAR(128) NOT NULL COMMENT 'SKU名称快照',
    `spec_text` VARCHAR(255) DEFAULT NULL COMMENT '商品规格快照',
    `unit_name` VARCHAR(16) NOT NULL COMMENT '销售单位快照',
    `image_url` VARCHAR(512) DEFAULT NULL COMMENT '商品图片快照',
    `unit_price_cent` BIGINT NOT NULL COMMENT '成交单价（分）',
    `quantity` INT NOT NULL COMMENT '购买数量',
    `amount_cent` BIGINT NOT NULL COMMENT '明细金额（分）',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_item_sku` (`order_id`, `sku_id`),
    KEY `idx_order_item_spu` (`spu_id`),
    KEY `idx_order_item_sku` (`sku_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- 配送与提货核销
CREATE TABLE `dd_delivery_batch` (
    `id` BIGINT NOT NULL COMMENT '配送批次ID',
    `batch_no` VARCHAR(64) NOT NULL COMMENT '配送批次编号',
    `pickup_point_id` BIGINT NOT NULL COMMENT '配送自提点ID',
    `pickup_date` DATE NOT NULL COMMENT '计划提货日期',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '批次状态：0待配送，1配送中，2已收货',
    `dispatch_time` DATETIME DEFAULT NULL COMMENT '发出时间',
    `receive_time` DATETIME DEFAULT NULL COMMENT '到货确认时间',
    `receive_leader_id` BIGINT DEFAULT NULL COMMENT '确认收货团长ID',
    `remark` VARCHAR(500) DEFAULT NULL COMMENT '配送备注',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_delivery_batch_no` (`batch_no`),
    KEY `idx_delivery_batch_point` (`pickup_point_id`, `pickup_date`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送批次表';

CREATE TABLE `dd_delivery_batch_order` (
    `id` BIGINT NOT NULL COMMENT '关联记录ID',
    `batch_id` BIGINT NOT NULL COMMENT '配送批次ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_delivery_order` (`order_id`),
    KEY `idx_delivery_batch_order_batch` (`batch_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送批次订单关联表';

CREATE TABLE `dd_delivery_feedback` (
    `id` BIGINT NOT NULL COMMENT '异常反馈ID',
    `batch_id` BIGINT NOT NULL COMMENT '配送批次ID',
    `pickup_point_id` BIGINT NOT NULL COMMENT '自提点ID',
    `leader_id` BIGINT NOT NULL COMMENT '反馈团长ID',
    `sku_id` BIGINT DEFAULT NULL COMMENT '涉及商品SKU ID',
    `feedback_type` TINYINT NOT NULL COMMENT '异常类型：1短缺，2破损，3其他',
    `quantity` INT DEFAULT NULL COMMENT '异常商品数量',
    `content` VARCHAR(500) NOT NULL COMMENT '异常说明',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    KEY `idx_delivery_feedback_batch` (`batch_id`),
    KEY `idx_delivery_feedback_point` (`pickup_point_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送异常反馈表';

CREATE TABLE `dd_pickup_verify_log` (
    `id` BIGINT NOT NULL COMMENT '核销记录ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `pickup_point_id` BIGINT NOT NULL COMMENT '自提点ID',
    `leader_id` BIGINT NOT NULL COMMENT '核销团长ID',
    `pickup_code` VARCHAR(32) NOT NULL COMMENT '核销提货码',
    `verify_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '核销时间',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_pickup_verify_order` (`order_id`),
    KEY `idx_pickup_verify_point` (`pickup_point_id`, `verify_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='提货核销记录表';

-- 售后退款与商品评价
CREATE TABLE `dd_refund` (
    `id` BIGINT NOT NULL COMMENT '退款记录ID',
    `refund_no` VARCHAR(64) NOT NULL COMMENT '退款单号',
    `order_id` BIGINT NOT NULL COMMENT '关联订单ID',
    `user_id` BIGINT NOT NULL COMMENT '申请人移动端用户ID',
    `refund_amount_cent` BIGINT NOT NULL COMMENT '申请退款金额（分）',
    `reason` VARCHAR(128) NOT NULL COMMENT '退款原因',
    `description` VARCHAR(500) DEFAULT NULL COMMENT '退款说明',
    `image_urls` TEXT COMMENT '退款凭证图片相对路径JSON数组',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '退款状态：0待审核，1审核通过，2审核拒绝，3已退款',
    `audit_by` BIGINT DEFAULT NULL COMMENT '审核人后台用户ID',
    `audit_time` DATETIME DEFAULT NULL COMMENT '审核时间',
    `audit_remark` VARCHAR(255) DEFAULT NULL COMMENT '审核意见',
    `refund_time` DATETIME DEFAULT NULL COMMENT '退款完成时间',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_refund_no` (`refund_no`),
    KEY `idx_refund_order` (`order_id`, `status`),
    KEY `idx_refund_user` (`user_id`, `create_time`),
    KEY `idx_refund_status` (`status`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='售后退款申请表';

CREATE TABLE `dd_product_review` (
    `id` BIGINT NOT NULL COMMENT '商品评价ID',
    `order_item_id` BIGINT NOT NULL COMMENT '订单明细ID',
    `user_id` BIGINT NOT NULL COMMENT '评价用户ID',
    `spu_id` BIGINT NOT NULL COMMENT '商品SPU ID',
    `sku_id` BIGINT NOT NULL COMMENT '商品SKU ID',
    `score` TINYINT NOT NULL COMMENT '评分：1至5星',
    `content` VARCHAR(1000) DEFAULT NULL COMMENT '评价内容',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '展示状态：0隐藏，1显示',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_review_order_item` (`order_item_id`),
    KEY `idx_review_spu` (`spu_id`, `status`, `create_time`),
    KEY `idx_review_user` (`user_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品评价表';

-- 商城运营
CREATE TABLE `dd_banner` (
    `id` BIGINT NOT NULL COMMENT '轮播图ID',
    `title` VARCHAR(128) NOT NULL COMMENT '轮播图标题',
    `image_url` VARCHAR(512) NOT NULL COMMENT '图片相对路径',
    `jump_type` TINYINT NOT NULL DEFAULT 0 COMMENT '跳转类型：0不跳转，1商品详情，2商品分类',
    `target_id` BIGINT DEFAULT NULL COMMENT '目标商品SPU或分类ID',
    `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `create_by` BIGINT DEFAULT NULL COMMENT '创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    KEY `idx_banner_status_sort` (`status`, `is_delete`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商城轮播图表';

CREATE TABLE `dd_product_favorite` (
    `id` BIGINT NOT NULL COMMENT '收藏记录ID',
    `user_id` BIGINT NOT NULL COMMENT '移动端用户ID',
    `spu_id` BIGINT NOT NULL COMMENT '收藏商品SPU ID',
    `create_by` BIGINT DEFAULT NULL COMMENT '后台创建人',
    `update_by` BIGINT DEFAULT NULL COMMENT '后台更新人',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `is_delete` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：0正常，1删除',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_favorite_user_spu` (`user_id`, `spu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品收藏表';
