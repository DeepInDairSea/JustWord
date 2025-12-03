-- 用户统计数据表索引优化
-- 确保所有查询字段都有索引，提高查询性能

-- user_statistics 表索引
-- user_id 已有唯一索引，无需重复创建
-- ALTER TABLE user_statistics ADD UNIQUE INDEX idx_user_id (user_id);

-- content 表索引（用于统计用户发布内容数）
-- 确保 user_id 有索引
ALTER TABLE content ADD INDEX IF NOT EXISTS idx_user_id (user_id);
ALTER TABLE content ADD INDEX IF NOT EXISTS idx_user_create_time (user_id, create_time);

-- user_content 表索引（用于统计收藏数）
-- 确保 user_id 和 content_id 有索引
ALTER TABLE user_content ADD INDEX IF NOT EXISTS idx_user_id (user_id);
ALTER TABLE user_content ADD INDEX IF NOT EXISTS idx_content_id (content_id);
ALTER TABLE user_content ADD INDEX IF NOT EXISTS idx_user_content (user_id, content_id);

-- user_like 表索引（用于统计点赞数）
-- 确保 user_id 和 content_id 有索引
ALTER TABLE user_like ADD INDEX IF NOT EXISTS idx_user_id (user_id);
ALTER TABLE user_like ADD INDEX IF NOT EXISTS idx_content_id (content_id);
ALTER TABLE user_like ADD INDEX IF NOT EXISTS idx_user_content (user_id, content_id);

-- user_follow 表索引（用于统计关注数和粉丝数）
-- 确保 follower_id 和 followee_id 有索引
ALTER TABLE user_follow ADD INDEX IF NOT EXISTS idx_follower_id (follower_id);
ALTER TABLE user_follow ADD INDEX IF NOT EXISTS idx_followee_id (followee_id);
ALTER TABLE user_follow ADD INDEX IF NOT EXISTS idx_follower_followee (follower_id, followee_id);

-- comment 表索引（用于统计评论数）
-- 确保 content_id 和 user_id 有索引
ALTER TABLE comment ADD INDEX IF NOT EXISTS idx_content_id (content_id);
ALTER TABLE comment ADD INDEX IF NOT EXISTS idx_user_id (user_id);
ALTER TABLE comment ADD INDEX IF NOT EXISTS idx_content_create_time (content_id, create_time);





