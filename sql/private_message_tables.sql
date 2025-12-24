-- 私信会话列表表（用于快速展示"最近聊天的人"）
CREATE TABLE IF NOT EXISTS `conversation_list` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `other_user_id` BIGINT NOT NULL COMMENT '对方用户ID',
    `last_message_id` BIGINT NULL COMMENT '最后一条消息ID',
    `last_message_content` VARCHAR(500) NULL COMMENT '最后一条消息内容（冗余，用于快速展示）',
    `last_message_time` DATETIME NOT NULL COMMENT '最后一条消息时间',
    `unread_count` INT NOT NULL DEFAULT 0 COMMENT '未读消息数',
    `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '是否删除（0=否，1=是）',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_other` (`user_id`, `other_user_id`),
    INDEX `idx_user_time` (`user_id`, `is_deleted`, `last_message_time` DESC),
    INDEX `idx_other_user` (`other_user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='私信会话列表表';

-- 优化 messages 表的索引（如果还没有的话）
-- ALTER TABLE `messages` ADD INDEX IF NOT EXISTS `idx_conversation` (`sender_id`, `receiver_id`, `create_time` DESC);
-- ALTER TABLE `messages` ADD INDEX IF NOT EXISTS `idx_receiver_unread` (`receiver_id`, `status`, `create_time` DESC);

