-- 给content表添加comment_count字段
-- 用于缓存评论数量，提升查询性能

-- 添加comment_count字段
ALTER TABLE `content` 
ADD COLUMN `comment_count` INT DEFAULT 0 COMMENT '评论数量' AFTER `view_count`;

-- 初始化已有数据的comment_count（从comment表统计）
UPDATE `content` c
SET `comment_count` = (
    SELECT COUNT(*) 
    FROM `comment` 
    WHERE `content_id` = c.`id`
);

-- 添加索引（如果需要根据评论数排序）
-- CREATE INDEX `idx_content_comment_count` ON `content`(`comment_count`);

