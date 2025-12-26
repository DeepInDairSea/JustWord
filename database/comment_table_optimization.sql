-- 评论表优化SQL
-- 基于现有表结构，优化索引以提升查询性能

-- 1. 检查并优化现有索引
-- 建议保留以下索引（如果不存在则创建）：

-- 内容ID索引（用于查询某内容的所有评论）
-- 如果 idx_content_id 或 idx_comment_content_id 已存在，可跳过
CREATE INDEX IF NOT EXISTS idx_comment_content_id ON comment(content_id);

-- 用户ID索引（用于查询某用户的所有评论）
-- 如果 idx_user_id 或 idx_comment_user_id 已存在，可跳过
CREATE INDEX IF NOT EXISTS idx_comment_user_id ON comment(user_id);

-- 父评论ID索引（用于查询回复）
-- 如果 idx_parent_id 已存在，可跳过
CREATE INDEX IF NOT EXISTS idx_comment_parent_id ON comment(parent_id);

-- 创建时间索引（用于排序）
-- 如果 idx_create_time 已存在，可跳过
CREATE INDEX IF NOT EXISTS idx_comment_create_time ON comment(create_time);

-- 2. 组合索引优化（提升查询性能）

-- 内容ID + 创建时间组合索引（用于按内容查询最新评论，已存在 idx_comment_content_tim）
-- 如果已存在，可跳过
CREATE INDEX IF NOT EXISTS idx_comment_content_time ON comment(content_id, create_time DESC);

-- 父评论ID + 创建时间组合索引（用于查询回复列表）
CREATE INDEX IF NOT EXISTS idx_comment_parent_time ON comment(parent_id, create_time ASC);

-- 3. 删除冗余索引（如果存在重复索引）
-- 注意：执行前请先检查，避免误删
-- DROP INDEX IF EXISTS idx_content_id;  -- 如果与 idx_comment_content_id 重复
-- DROP INDEX IF EXISTS idx_user_id;      -- 如果与 idx_comment_user_id 重复

-- 4. 表结构检查（当前表结构已满足需求，无需修改）
-- 字段：id, content_id, user_id, parent_id, text, like_count, create_time, update_time
-- 所有必要字段已存在，无需添加新字段

