-- 给content表添加favorite_count字段
-- 用于缓存收藏数量，提升查询性能

-- 1. 添加favorite_count字段
ALTER TABLE `content` 
ADD COLUMN `favorite_count` INT DEFAULT 0 COMMENT '收藏数量' AFTER `comment_count`;

-- 2. 初始化已有数据的favorite_count（从user_content表统计）
-- user_content表专门用于收藏，直接统计每个content_id的记录数
UPDATE `content` c
SET `favorite_count` = (
    SELECT COUNT(*) 
    FROM `user_content` 
    WHERE `content_id` = c.`id`
);

-- 3. 添加索引（用于根据收藏数排序或筛选）
CREATE INDEX `idx_content_favorite_count` ON `content`(`favorite_count`);

-- 4. 可选：如果需要同时按收藏数和点赞数排序，可以创建复合索引
-- CREATE INDEX `idx_content_like_favorite` ON `content`(`like_count`, `favorite_count` DESC);

-- 5. 可选：如果需要按收藏数、点赞数、评论数综合排序，可以创建复合索引
-- CREATE INDEX `idx_content_interaction` ON `content`(`like_count` DESC, `favorite_count` DESC, `comment_count` DESC);

