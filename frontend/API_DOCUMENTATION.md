# 用户中心内容搜索和筛选 - 后端API文档

## 概述
本文档列出了用户中心内容列表搜索、筛选和排序功能所需的后端API接口。

---

## 1. 获取用户内容列表（带搜索和筛选）

### 接口地址
```
GET /api/content/user/{userId}
```

### 请求参数

| 参数名 | 类型 | 必需 | 说明 | 示例 |
|--------|------|------|------|------|
| userId | Path | ✓ | 用户ID | 123 |
| page | Query | ✓ | 当前页码 | 1 |
| pageSize | Query | ✓ | 每页数量 | 10 |
| keyword | Query | ✗ | 搜索关键词 | "Vue" |
| type | Query | ✗ | 内容类型（text/image/video） | "text" |
| startDate | Query | ✗ | 开始日期（YYYY-MM-DD） | "2024-01-01" |
| endDate | Query | ✗ | 结束日期（YYYY-MM-DD） | "2024-12-31" |
| sortBy | Query | ✗ | 排序字段（createTime/viewCount/likeCount） | "createTime" |
| sortOrder | Query | ✗ | 排序顺序（ASC/DESC） | "DESC" |

### 请求示例
```
GET /api/content/user/123?page=1&pageSize=10&keyword=Vue&type=text&startDate=2024-01-01&endDate=2024-12-31&sortBy=createTime&sortOrder=DESC
```

### 响应格式

#### 成功响应 (200 OK)
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "list": [
      {
        "id": 1,
        "userId": 123,
        "text": "这是一条内容",
        "type": "text",
        "createTime": "2024-11-26T10:30:00Z",
        "updateTime": "2024-11-26T10:30:00Z",
        "viewCount": 100,
        "likeCount": 25,
        "commentCount": 5
      },
      {
        "id": 2,
        "userId": 123,
        "text": "这是另一条内容",
        "type": "image",
        "imageUrl": "https://example.com/image.jpg",
        "createTime": "2024-11-25T15:20:00Z",
        "updateTime": "2024-11-25T15:20:00Z",
        "viewCount": 250,
        "likeCount": 50,
        "commentCount": 10
      }
    ],
    "total": 45,
    "page": 1,
    "pageSize": 10,
    "totalPages": 5
  }
}
```

#### 错误响应 (400/404/500)
```json
{
  "code": 400,
  "message": "参数错误或用户不存在",
  "data": null
}
```

### 响应字段说明

| 字段 | 类型 | 说明 |
|------|------|------|
| list | Array | 内容列表 |
| list[].id | Number | 内容ID |
| list[].userId | Number | 用户ID |
| list[].text | String | 内容文本 |
| list[].type | String | 内容类型（text/image/video） |
| list[].imageUrl | String | 图片URL（仅type=image时） |
| list[].videoUrl | String | 视频URL（仅type=video时） |
| list[].createTime | String | 创建时间（ISO 8601格式） |
| list[].updateTime | String | 更新时间（ISO 8601格式） |
| list[].viewCount | Number | 浏览次数 |
| list[].likeCount | Number | 点赞数 |
| list[].commentCount | Number | 评论数 |
| total | Number | 总记录数 |
| page | Number | 当前页码 |
| pageSize | Number | 每页数量 |
| totalPages | Number | 总页数 |

---

## 2. 后端实现要求

### 2.1 搜索功能
- **keyword 参数**：对内容的 `text` 字段进行模糊搜索
  - 支持多关键词搜索（可用空格或逗号分隔）
  - 不区分大小写
  - 使用全文搜索或LIKE查询

### 2.2 筛选功能

#### 内容类型筛选 (type)
- 支持值：`text`、`image`、`video`
- 空值表示不筛选
- 可扩展其他类型

#### 日期范围筛选 (startDate/endDate)
- 格式：`YYYY-MM-DD`
- 包含边界值（startDate 和 endDate 都包含）
- 仅 startDate：查询该日期之后的内容
- 仅 endDate：查询该日期之前的内容
- 两者都有：查询日期范围内的内容

### 2.3 排序功能

| sortBy值 | sortOrder | 说明 |
|---------|-----------|------|
| createTime | DESC | 最新发布（默认） |
| createTime | ASC | 最早发布 |
| viewCount | DESC | 热度最高 |
| likeCount | DESC | 点赞最多 |

### 2.4 分页处理
- page：从1开始
- pageSize：建议支持 5, 10, 20, 50
- 返回 totalPages 便于前端计算

### 2.5 性能优化建议
1. **数据库索引**
   - 在 `userId` 字段创建索引
   - 在 `createTime` 字段创建索引
   - 在 `type` 字段创建索引
   - 考虑复合索引：(userId, createTime)、(userId, type)

2. **查询优化**
   - 使用分页避免一次加载过多数据
   - 对 keyword 搜索考虑使用全文索引
   - 缓存热门查询结果

3. **响应优化**
   - 只返回必要字段
   - 考虑使用 CDN 缓存图片/视频 URL

---

## 3. 前端调用示例

### 3.1 API 模块更新 (`src/api/content.ts`)

```typescript
import request from '@/utils/request'

export interface ContentQueryParams {
  keyword?: string
  type?: string
  startDate?: string
  endDate?: string
  sortBy?: string
  sortOrder?: string
}

export function getUserContentList(
  userId: number,
  page: number,
  pageSize: number,
  params?: ContentQueryParams
) {
  return request.get(`/api/content/user/${userId}`, {
    params: {
      page,
      pageSize,
      ...params
    }
  })
}
```

### 3.2 前端参数构建

前端已在 `buildQueryParams()` 方法中实现，自动将UI状态转换为API参数：

```typescript
const buildQueryParams = () => {
  const params: Record<string, any> = {}

  if (searchKeyword.value) {
    params.keyword = searchKeyword.value
  }

  if (filterType.value) {
    params.type = filterType.value
  }

  if (dateRange.value && dateRange.value.length === 2) {
    params.startDate = dateRange.value[0].toISOString().split('T')[0]
    params.endDate = dateRange.value[1].toISOString().split('T')[0]
  }

  if (sortBy.value) {
    const [field, order] = sortBy.value.split('_')
    params.sortBy = field
    params.sortOrder = order.toUpperCase()
  }

  return params
}
```

---

## 4. 错误处理

### 常见错误码

| 错误码 | 说明 | 处理方式 |
|--------|------|---------|
| 400 | 参数错误（如无效的日期格式） | 前端验证参数 |
| 401 | 未授权 | 重定向到登录 |
| 404 | 用户不存在 | 显示用户不存在提示 |
| 500 | 服务器错误 | 显示通用错误提示 |

### 错误响应示例
```json
{
  "code": 400,
  "message": "Invalid date format. Expected YYYY-MM-DD",
  "data": null
}
```

---

## 5. 测试用例

### 5.1 基础查询
```
GET /api/content/user/123?page=1&pageSize=10
```
预期：返回用户123的最新10条内容

### 5.2 关键词搜索
```
GET /api/content/user/123?page=1&pageSize=10&keyword=Vue
```
预期：返回用户123包含"Vue"的内容

### 5.3 类型筛选
```
GET /api/content/user/123?page=1&pageSize=10&type=image
```
预期：返回用户123的所有图片内容

### 5.4 日期范围筛选
```
GET /api/content/user/123?page=1&pageSize=10&startDate=2024-01-01&endDate=2024-12-31
```
预期：返回用户123在2024年发布的内容

### 5.5 组合查询
```
GET /api/content/user/123?page=1&pageSize=10&keyword=Vue&type=text&startDate=2024-11-01&sortBy=viewCount&sortOrder=DESC
```
预期：返回用户123在2024年11月以后发布的、包含"Vue"的文字内容，按热度排序

---

## 6. 数据库表结构参考

### content 表
```sql
CREATE TABLE content (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL COMMENT '用户ID',
  text LONGTEXT COMMENT '内容文本',
  type VARCHAR(20) NOT NULL DEFAULT 'text' COMMENT '内容类型: text, image, video',
  image_url VARCHAR(500) COMMENT '图片URL',
  video_url VARCHAR(500) COMMENT '视频URL',
  view_count INT DEFAULT 0 COMMENT '浏览次数',
  like_count INT DEFAULT 0 COMMENT '点赞数',
  comment_count INT DEFAULT 0 COMMENT '评论数',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  is_deleted TINYINT DEFAULT 0 COMMENT '是否删除',
  
  INDEX idx_user_id (user_id),
  INDEX idx_create_time (create_time),
  INDEX idx_type (type),
  INDEX idx_user_create (user_id, create_time),
  FULLTEXT INDEX ft_text (text)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

---

## 7. 扩展建议

### 7.1 可添加的功能
- [ ] 内容标签筛选
- [ ] 内容状态筛选（草稿/已发布/已删除）
- [ ] 互动量综合排序（热度 = 浏览 + 点赞 + 评论）
- [ ] 搜索历史记录
- [ ] 搜索建议/自动完成

### 7.2 性能监控
- 记录慢查询日志
- 监控搜索关键词热度
- 定期分析查询性能

---

**文档版本**：1.0  
**最后更新**：2024-11-26  
**维护人**：开发团队























