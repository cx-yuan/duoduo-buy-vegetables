-- ========================================
-- 用户表
-- ========================================
CREATE TABLE IF NOT EXISTS `user` (
  `id` bigint NOT NULL COMMENT '用户id（雪花ID）',
  `nickname` varchar(64) DEFAULT NULL COMMENT '昵称',
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像URL',
  `bio` varchar(255) DEFAULT NULL COMMENT '个人简介',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0=禁用 1=正常',
  `source_type` tinyint DEFAULT NULL COMMENT '来源：1=后台创建 2=手机号注册 3=微信小程序 4=微信公众号 5=邮箱注册',
  `register_time` datetime DEFAULT NULL COMMENT '注册时间',
  `last_active_time` datetime DEFAULT NULL COMMENT '最后活跃时间',
  `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0=未删除 1=已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_status_is_delete` (`status`, `is_delete`),
  KEY `idx_last_active_time` (`last_active_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ========================================
-- 用户敏感信息表
-- ========================================
CREATE TABLE IF NOT EXISTS `user_sensitive_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID（关联 user.id）',
  `open_id` varchar(128) DEFAULT NULL COMMENT '微信openId',
  `union_id` varchar(128) DEFAULT NULL COMMENT '微信unionId',
  `mini_app_id` varchar(64) DEFAULT NULL COMMENT '小程序appId',
  `official_app_id` varchar(64) DEFAULT NULL COMMENT '公众号appId',
  `phone` varchar(20) DEFAULT NULL COMMENT '手机号（uni-app / H5 登录使用）',
  `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0=未删除 1=已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_id` (`user_id`),
  KEY `idx_open_id` (`open_id`),
  KEY `idx_union_id` (`union_id`),
  KEY `idx_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户敏感信息表';

-- ========================================
-- 用户登录会话表（审计/踢线/多端登录记录）
-- ========================================
CREATE TABLE IF NOT EXISTS `user_login_session` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `token` varchar(128) NOT NULL COMMENT '登录 token',
  `login_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
  `expire_time` datetime DEFAULT NULL COMMENT '过期时间',
  `device_type` varchar(32) DEFAULT NULL COMMENT '设备类型：mini/uni/h5/admin',
  `client_ip` varchar(64) DEFAULT NULL COMMENT '客户端IP',
  `status` tinyint NOT NULL DEFAULT 1 COMMENT '状态：0=失效 1=有效',
  `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志：0=未删除 1=已删除',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_token` (`token`),
  KEY `idx_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户登录会话表';

-- ========================================
-- IM 会话表（每个用户维护自己的会话记录）
-- ========================================
CREATE TABLE IF NOT EXISTS `im_conversation` (
                                                 `id` bigint NOT NULL COMMENT '主键ID',
                                                 `conversation_id` varchar(128) NOT NULL COMMENT '会话唯一标识 (单聊: smallId_bigId, 群聊: group_{groupId})',
    `type` tinyint NOT NULL DEFAULT 1 COMMENT '会话类型: 1=单聊 2=群聊',
    `user_id` bigint NOT NULL COMMENT '会话所属用户ID',
    `target_id` bigint NOT NULL COMMENT '对方用户ID(单聊) 或 群ID(群聊)',
    `last_msg_id` bigint DEFAULT NULL COMMENT '最后一条消息ID',
    `last_msg_content` varchar(500) DEFAULT NULL COMMENT '最后一条消息内容摘要',
    `last_msg_time` datetime(3) DEFAULT NULL COMMENT '最后一条消息时间',
    `unread_count` int NOT NULL DEFAULT 0 COMMENT '未读消息数',
    `is_top` tinyint NOT NULL DEFAULT 0 COMMENT '是否置顶: 0=否 1=是',
    `is_mute` tinyint NOT NULL DEFAULT 0 COMMENT '是否免打扰: 0=否 1=是',
    `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志: 0=未删除 1=已删除',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_conv` (`user_id`, `conversation_id`),
    KEY `idx_user_last_time` (`user_id`, `is_delete`, `last_msg_time` DESC)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM会话表';

-- ========================================
-- IM 消息表
-- ========================================
CREATE TABLE IF NOT EXISTS `im_message` (
                                            `id` bigint NOT NULL COMMENT '主键ID (雪花ID, 全局有序)',
                                            `conversation_id` varchar(128) NOT NULL COMMENT '会话标识',
    `sender_id` bigint NOT NULL COMMENT '发送者用户ID',
    `receiver_id` bigint DEFAULT NULL COMMENT '接收者用户ID (单聊时有值)',
    `group_id` bigint DEFAULT NULL COMMENT '群ID (群聊时有值)',
    `msg_type` tinyint NOT NULL DEFAULT 1 COMMENT '消息类型: 1=文本 2=图片 3=语音 4=视频 5=文件 6=系统通知',
    `content` text COMMENT '消息内容 (文本为纯文本, 媒体类型为JSON含url等)',
    `client_msg_id` varchar(64) DEFAULT NULL COMMENT '客户端消息ID（与 sender_id 组合唯一，用于去重）',
    `extra` varchar(1000) DEFAULT NULL COMMENT '扩展字段JSON',
    `status` tinyint NOT NULL DEFAULT 0 COMMENT '消息状态: 0=未送达 1=已送达 2=已读 3=已撤回',
    `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志: 0=未删除 1=已删除',
    `create_time` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发送时间',
    `update_time` datetime(3) DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_conv_create` (`conversation_id`, `create_time` DESC),
    KEY `idx_sender` (`sender_id`),
    KEY `idx_receiver_status` (`receiver_id`, `status`),
    UNIQUE KEY `uk_sender_client_msg` (`sender_id`, `client_msg_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM消息表';

-- ========================================
-- IM 群组表
-- ========================================
CREATE TABLE IF NOT EXISTS `im_group` (
                                          `id` bigint NOT NULL COMMENT '主键ID',
                                          `name` varchar(128) NOT NULL COMMENT '群名称',
    `avatar` varchar(255) DEFAULT NULL COMMENT '群头像',
    `owner_id` bigint NOT NULL COMMENT '群主用户ID',
    `notice` varchar(1000) DEFAULT NULL COMMENT '群公告',
    `max_member` int NOT NULL DEFAULT 500 COMMENT '最大成员数',
    `member_count` int NOT NULL DEFAULT 0 COMMENT '当前成员数',
    `status` tinyint NOT NULL DEFAULT 1 COMMENT '群状态: 0=已解散 1=正常',
    `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志: 0=未删除 1=已删除',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_owner` (`owner_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM群组表';

-- ========================================
-- IM 群成员表
-- ========================================
CREATE TABLE IF NOT EXISTS `im_group_member` (
                                                 `id` bigint NOT NULL COMMENT '主键ID',
                                                 `group_id` bigint NOT NULL COMMENT '群ID',
                                                 `user_id` bigint NOT NULL COMMENT '用户ID',
                                                 `role` tinyint NOT NULL DEFAULT 0 COMMENT '角色: 0=普通成员 1=管理员 2=群主',
                                                 `nickname` varchar(64) DEFAULT NULL COMMENT '群内昵称',
    `is_mute` tinyint NOT NULL DEFAULT 0 COMMENT '是否禁言: 0=否 1=是',
    `join_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    `is_delete` tinyint NOT NULL DEFAULT 0 COMMENT '删除标志: 0=未删除 1=已删除',
    `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_group_user` (`group_id`, `user_id`),
    KEY `idx_user` (`user_id`)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM群成员表';

