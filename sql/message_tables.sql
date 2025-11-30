-- 消息表
CREATE TABLE IF NOT EXISTS `messages` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '消息ID',
    `sender_id` BIGINT NOT NULL COMMENT '发送者ID',
    `receiver_id` BIGINT NOT NULL COMMENT '接收者ID',
    `content` TEXT NOT NULL COMMENT '消息内容',
    `message_type` VARCHAR(20) NOT NULL DEFAULT 'text' COMMENT '消息类型（text/image/file等）',
    `status` VARCHAR(20) NOT NULL DEFAULT 'sent' COMMENT '消息状态（sent/delivered/read）',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `delivered_time` DATETIME NULL COMMENT '送达时间',
    `read_time` DATETIME NULL COMMENT '已读时间',
    PRIMARY KEY (`id`),
    INDEX `idx_receiver_status_time` (`receiver_id`, `status`, `create_time`),
    INDEX `idx_sender_receiver` (`sender_id`, `receiver_id`),
    INDEX `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息表';

-- 用户连接表
CREATE TABLE IF NOT EXISTS `user_connections` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `connection_id` VARCHAR(100) NOT NULL COMMENT '连接ID（WebSocket Session ID）',
    `online_status` VARCHAR(20) NOT NULL DEFAULT 'offline' COMMENT '在线状态（online/offline）',
    `last_active_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '最后活跃时间',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_id` (`user_id`),
    INDEX `idx_connection_id` (`connection_id`),
    INDEX `idx_online_status` (`online_status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户连接表';



