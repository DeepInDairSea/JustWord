# 数据库表设计建议

## 1. 用户统计数据表 (user_statistics)

用于缓存用户的统计数据，提高查询性能。

```sql
CREATE TABLE `user_statistics` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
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
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户统计数据表';
```

**说明**：
- 可以实时计算，也可以定时更新缓存
- 建议使用定时任务（如每天凌晨）更新统计数据
- 用户操作时也可以实时更新（点赞、发布等）

## 2. 草稿表 (drafts)

用于保存用户未发布的内容草稿。

```sql
CREATE TABLE `drafts` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `title` VARCHAR(200) COMMENT '草稿标题（可选）',
  `content` TEXT NOT NULL COMMENT '草稿内容',
  `content_type` VARCHAR(20) DEFAULT 'text' COMMENT '内容类型：text/image/video',
  `images` JSON COMMENT '图片URL列表（JSON格式）',
  `tags` JSON COMMENT '标签列表（JSON格式）',
  `is_auto_save` TINYINT(1) DEFAULT 0 COMMENT '是否自动保存',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_update_time` (`update_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='草稿表';
```

## 3. 通知表 (notifications)

用于存储用户的通知消息（点赞、评论、关注等）。

```sql
CREATE TABLE `notifications` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL COMMENT '接收通知的用户ID',
  `type` VARCHAR(50) NOT NULL COMMENT '通知类型：like/comment/follow/reply/system',
  `sender_id` BIGINT COMMENT '发送者ID（系统通知为NULL）',
  `content_id` BIGINT COMMENT '关联的内容ID（如果适用）',
  `comment_id` BIGINT COMMENT '关联的评论ID（如果适用）',
  `title` VARCHAR(200) COMMENT '通知标题',
  `content` TEXT COMMENT '通知内容',
  `is_read` TINYINT(1) DEFAULT 0 COMMENT '是否已读',
  `read_time` DATETIME COMMENT '阅读时间',
  `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_is_read` (`is_read`),
  INDEX `idx_create_time` (`create_time`),
  INDEX `idx_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知表';
```

## 4. 用户设置表 (user_settings)

用于存储用户的个性化设置。

```sql
CREATE TABLE `user_settings` (
  `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
  `user_id` BIGINT NOT NULL UNIQUE COMMENT '用户ID',
  `privacy_level` VARCHAR(20) DEFAULT 'public' COMMENT '隐私级别：public/friends/private',
  `email_notification` TINYINT(1) DEFAULT 1 COMMENT '邮件通知开关',
  `push_notification` TINYINT(1) DEFAULT 1 COMMENT '推送通知开关',
  `like_notification` TINYINT(1) DEFAULT 1 COMMENT '点赞通知开关',
  `comment_notification` TINYINT(1) DEFAULT 1 COMMENT '评论通知开关',
  `follow_notification` TINYINT(1) DEFAULT 1 COMMENT '关注通知开关',
  `theme` VARCHAR(20) DEFAULT 'light' COMMENT '主题：light/dark/auto',
  `language` VARCHAR(10) DEFAULT 'zh-CN' COMMENT '语言设置',
  `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  INDEX `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户设置表';
```

## 推荐实现顺序

1. **第一阶段**：实现数据统计功能
   - 添加 `user_statistics` 表
   - 创建统计数据的查询接口
   - 前端实现数据统计页面

2. **第二阶段**：实现草稿箱功能
   - 添加 `drafts` 表
   - 实现草稿的保存、编辑、删除接口
   - 前端实现草稿箱页面

3. **第三阶段**：实现消息中心
   - 添加 `notifications` 表
   - 实现通知的创建、查询、标记已读接口
   - 前端实现消息中心页面

4. **第四阶段**：实现用户设置
   - 添加 `user_settings` 表
   - 实现设置的保存和读取接口
   - 前端实现设置页面

