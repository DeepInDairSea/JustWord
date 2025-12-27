-- 为 messages 表添加发送者昵称和头像字段
-- 用于快速展示，避免每次都关联查询用户表

ALTER TABLE messages 
ADD COLUMN sender_nickname VARCHAR(50) COMMENT '发送者昵称' AFTER sender_id,
ADD COLUMN sender_avatar VARCHAR(500) COMMENT '发送者头像URL' AFTER sender_nickname;

-- 添加索引以提升查询性能
CREATE INDEX idx_sender_id ON messages(sender_id);
CREATE INDEX idx_receiver_id ON messages(receiver_id);
CREATE INDEX idx_create_time ON messages(create_time);











