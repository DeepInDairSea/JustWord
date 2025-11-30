-- 用户统计数据表
CREATE TABLE IF NOT EXISTS `user_statistics` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL UNIQUE COMMENT '用户ID',
  `content_count` INT DEFAULT 0 COMMENT '发布内容总数',
  `like_count` INT DEFAULT 0 COMMENT '获得点赞总数',
  `favorite_count` INT DEFAULT 0 COMMENT '获得收藏总数',
  `view_count` BIGINT DEFAULT 0 COMMENT '总浏览量',
  `follower_count` INT DEFAULT 0 COMMENT '粉丝数',
  `following_count` INT DEFAULT 0 COMMENT '关注数',
  `comment_count` INT DEFAULT 0 COMMENT '评论总数',
  `last_updated` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后更新时间',
  INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户统计数据表';

