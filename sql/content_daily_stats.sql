-- 内容每日访问统计表
-- 用于记录每天的内容访问量，支持热点排行
CREATE TABLE IF NOT EXISTS `content_daily_stats` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `content_id` BIGINT NOT NULL COMMENT '内容ID',
  `stat_date` DATE NOT NULL COMMENT '统计日期（YYYY-MM-DD）',
  `view_count` INT DEFAULT 0 COMMENT '当日访问量',
  `like_count` INT DEFAULT 0 COMMENT '当日新增点赞数',
  `favorite_count` INT DEFAULT 0 COMMENT '当日新增收藏数',
  `is_deleted` TINYINT DEFAULT 0 COMMENT '是否逻辑删除（0=否，1=是，用于年度热点报告）',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY `uk_content_date` (`content_id`, `stat_date`),
  INDEX `idx_stat_date_view` (`stat_date`, `view_count` DESC, `is_deleted`),
  INDEX `idx_content_id` (`content_id`),
  INDEX `idx_is_deleted` (`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='内容每日访问统计表';

-- 用户每日访问统计表（基于其内容的访问量）
CREATE TABLE IF NOT EXISTS `user_daily_stats` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `stat_date` DATE NOT NULL COMMENT '统计日期（YYYY-MM-DD）',
  `total_view_count` INT DEFAULT 0 COMMENT '当日用户所有内容的总访问量',
  `content_count` INT DEFAULT 0 COMMENT '当日有访问的内容数',
  `is_deleted` TINYINT DEFAULT 0 COMMENT '是否逻辑删除（0=否，1=是，用于年度热点报告）',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  UNIQUE KEY `uk_user_date` (`user_id`, `stat_date`),
  INDEX `idx_stat_date_view` (`stat_date`, `total_view_count` DESC, `is_deleted`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_is_deleted` (`is_deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户每日访问统计表';

-- 为已有表添加逻辑删除字段（如果表已存在）
ALTER TABLE `content_daily_stats` 
ADD COLUMN IF NOT EXISTS `is_deleted` TINYINT DEFAULT 0 COMMENT '是否逻辑删除（0=否，1=是，用于年度热点报告）' AFTER `favorite_count`;

ALTER TABLE `user_daily_stats` 
ADD COLUMN IF NOT EXISTS `is_deleted` TINYINT DEFAULT 0 COMMENT '是否逻辑删除（0=否，1=是，用于年度热点报告）' AFTER `content_count`;

