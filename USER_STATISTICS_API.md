# 用户数据统计功能 - 后端接口文档

## 概述

已实现用户数据统计功能的后端接口，包括用户发布内容数、获得点赞数、浏览量、粉丝数、关注数等统计信息。

## 数据库表

### user_statistics 表

已创建 `sql/user_statistics.sql` 文件，包含用户统计数据表结构。

### comment 表

已创建 `sql/comment_table.sql` 文件，包含评论表结构。**注意**：需要先执行此 SQL 脚本创建评论表，评论数统计功能才能正常工作。

**字段说明：**
- `id`: 主键ID
- `user_id`: 用户ID（唯一）
- `content_count`: 发布内容总数
- `like_count`: 获得点赞总数
- `favorite_count`: 获得收藏总数
- `view_count`: 总浏览量
- `follower_count`: 粉丝数
- `following_count`: 关注数
- `comment_count`: 评论总数
- `last_updated`: 最后更新时间

**执行 SQL：**
```sql
-- 执行 sql/user_statistics.sql 文件创建表
```

## 后端接口

### 1. 获取用户统计数据

**接口地址：** `GET /user/{id}/statistics`

**请求参数：**
- `id` (Path): 用户ID

**响应示例：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 1,
    "contentCount": 10,
    "likeCount": 25,
    "favoriteCount": 5,
    "viewCount": 1000,
    "followerCount": 50,
    "followingCount": 30,
    "commentCount": 0
  }
}
```

**说明：**
- 如果缓存表中存在数据，直接返回缓存数据
- 如果缓存表中不存在数据，会重新计算并保存到缓存表

### 2. 刷新用户统计数据

**接口地址：** `POST /user/{id}/statistics/refresh`

**请求参数：**
- `id` (Path): 用户ID

**响应示例：**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 1,
    "contentCount": 10,
    "likeCount": 25,
    "favoriteCount": 5,
    "viewCount": 1000,
    "followerCount": 50,
    "followingCount": 30,
    "commentCount": 0
  }
}
```

**说明：**
- 强制重新计算用户统计数据
- 更新缓存表中的数据

## 实现细节

### 1. 实体类

- `UserStatistics`: 用户统计数据实体类
- `UserStatisticsVO`: 用户统计数据视图对象

### 2. Mapper 接口

- `UserStatisticsMapper`: 数据访问层接口
  - `selectByUserId`: 根据用户ID查询统计数据
  - `upsertStatistics`: 插入或更新统计数据

### 3. Service 层

- `IUserStatisticsService`: 服务接口
  - `getUserStatistics`: 获取用户统计数据
  - `refreshUserStatistics`: 刷新用户统计数据

- `UserStatisticsServiceImpl`: 服务实现
  - 通过 Feign 调用内容服务获取内容相关统计数据
  - 通过 UserFollowMapper 查询粉丝数和关注数
  - 支持缓存机制，提高查询性能

- `UserStatisticsScheduleTask`: 定时任务类
  - `refreshAllUserStatistics`: 每天凌晨 2 点刷新所有用户的统计数据
  - `refreshActiveUserStatistics`: 每小时刷新活跃用户的统计数据

### 4. Controller 层

- `UserController`: 用户控制器
  - 添加了获取和刷新统计数据的接口

### 5. Feign 客户端

- `ContentFeign`: 内容服务 Feign 客户端
  - `countByUserId`: 统计用户发布的内容数量
  - `sumLikeCountByUserId`: 统计用户获得的总点赞数
  - `sumViewCountByUserId`: 统计用户获得的总浏览量
  - `sumFavoriteCountByUserId`: 统计用户内容被收藏的总数
  - `sumCommentCountByUserId`: 统计用户内容收到的评论总数

### 6. 内容服务接口

- `ContentController`: 内容控制器
  - `GET /content/statistics/count/{userId}`: 统计用户发布的内容数量
  - `GET /content/statistics/like-sum/{userId}`: 统计用户获得的总点赞数
  - `GET /content/statistics/view-sum/{userId}`: 统计用户获得的总浏览量
  - `GET /content/statistics/favorite-sum/{userId}`: 统计用户内容被收藏的总数
  - `GET /content/statistics/comment-sum/{userId}`: 统计用户内容收到的评论总数

- `IContentService`: 内容服务接口
  - `countByUserId`: 统计用户发布的内容数量
  - `sumLikeCountByUserId`: 统计用户获得的总点赞数
  - `sumViewCountByUserId`: 统计用户获得的总浏览量
  - `sumFavoriteCountByUserId`: 统计用户内容被收藏的总数
  - `sumCommentCountByUserId`: 统计用户内容收到的评论总数

## 已实现功能

✅ **收藏数统计**：已实现统计用户内容被收藏总数的功能
- 接口：`GET /content/statistics/favorite-sum/{userId}`
- 实现逻辑：查询该用户发布的所有内容，统计这些内容在 `user_content` 表中被收藏的总次数

✅ **评论数统计**：已实现统计用户内容收到的评论总数的功能
- 接口：`GET /content/statistics/comment-sum/{userId}`
- 实现逻辑：查询该用户发布的所有内容，统计这些内容在 `comment` 表中收到的评论总数
- 数据库表：需要先执行 `sql/comment_table.sql` 创建评论表

## 定时任务

✅ **定时刷新统计数据**：已实现定时任务定期刷新统计数据
- **全量刷新**：每天凌晨 2 点执行，刷新所有用户的统计数据
  - Cron 表达式：`0 0 2 * * ?`
  - 执行类：`UserStatisticsScheduleTask.refreshAllUserStatistics()`
- **增量刷新**：每小时整点执行，刷新活跃用户的统计数据（最近 7 天内有更新的用户）
  - Cron 表达式：`0 0 * * * ?`
  - 执行类：`UserStatisticsScheduleTask.refreshActiveUserStatistics()`

**配置说明：**
- 定时任务已启用：在 `UserApplication` 类上添加了 `@EnableScheduling` 注解
- 定时任务类：`com.justword.user.schedule.UserStatisticsScheduleTask`
- 可以通过修改 Cron 表达式来调整执行时间

**自定义 Cron 表达式：**
- 如需修改执行时间，可以编辑 `UserStatisticsScheduleTask.java` 中的 Cron 表达式
- Cron 表达式格式：`秒 分 时 日 月 周`
- 示例：
  - `0 0 2 * * ?` - 每天凌晨 2 点
  - `0 0 */6 * * ?` - 每 6 小时执行一次
  - `0 0 0 * * ?` - 每天午夜执行

## 待完善功能

1. **缓存优化**：可以考虑使用 Redis 缓存统计数据，进一步提高性能
2. **异步执行**：可以考虑使用异步方式执行定时任务，避免阻塞主线程

## 使用示例

### 前端调用示例

```typescript
// 获取用户统计数据
const getStatistics = async (userId: number) => {
  const response = await fetch(`/api/user/${userId}/statistics`);
  const result = await response.json();
  return result.data;
};

// 刷新用户统计数据
const refreshStatistics = async (userId: number) => {
  const response = await fetch(`/api/user/${userId}/statistics/refresh`, {
    method: 'POST'
  });
  const result = await response.json();
  return result.data;
};
```

## 注意事项

1. 首次查询用户统计数据时，如果缓存表中没有数据，会自动计算并保存
2. 统计数据不是实时更新的，如果需要最新数据，可以调用刷新接口
3. 建议在用户发布内容、获得点赞等操作后，异步更新统计数据
4. 粉丝数和关注数是从 `user_follow` 表实时查询的，不需要缓存

