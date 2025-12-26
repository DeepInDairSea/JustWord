# Mobile API URL 修复总结

## 修复内容

根据 web 前端核对并修复了 mobile 端的所有 API URL，确保与后端和 web 前端一致。

## 修复的 API 路径

### 1. 内容相关 (Content)
- ✅ `getContentDetail`: `/content/${contentId}` → `/content/detail/${contentId}`
- ✅ `createContent`: 兼容字符串和对象两种调用方式
- ✅ `updateContent`: 新增，`PUT /content/${contentId}`
- ✅ `getUserContents`: `/content/user/${userId}` → `/content/user-contents/${userId}`

### 2. 点赞相关 (Like)
- ✅ `likeContent`: `/like/${contentId}` → `/like/add` (POST with body)
- ✅ `unlikeContent`: `DELETE /like/${contentId}` → `/like/remove` (POST with body)
- ✅ `checkLike`: 新增
- ✅ `getLikeCount`: 新增
- ✅ `batchCheckLiked`: 使用 `/content/status/batch` 批量接口
- ✅ `getLikeContents`: 新增
- ✅ `getUserLikeContents`: 新增

### 3. 收藏相关 (Favorite)
- ✅ `favoriteContent`: `/favorite/${contentId}` → `/favorite/add` (POST with body)
- ✅ `unfavoriteContent`: `DELETE /favorite/${contentId}` → `/favorite/remove` (POST with body)
- ✅ `checkFavorite`: 新增
- ✅ `getFavoriteCount`: 新增
- ✅ `batchCheckFavorited`: 使用 `/content/status/batch` 批量接口
- ✅ `getFavoriteContents`: 新增
- ✅ `getUserFavoriteContents`: 新增

### 4. 用户相关 (User)
- ✅ `batchGetUserProfiles`: 参数从 `{ userIds }` 改为 `{ ids: userIds }`

### 5. 认证相关 (Auth)
- ✅ 所有路径已正确，无需修改

### 6. 消息相关 (Message)
- ✅ 所有路径已正确，无需修改

### 7. 趋势相关 (Trend)
- ✅ 所有路径已正确，无需修改

## API 路径对照表

| 功能 | Web 前端 | Mobile (修复后) | 后端 |
|------|---------|----------------|------|
| 获取内容详情 | `/content/detail/${id}` | `/content/detail/${contentId}` | ✅ |
| 创建内容 | `/content/create` | `/content/create` | ✅ |
| 更新内容 | `/content/${id}` | `/content/${contentId}` | ✅ |
| 删除内容 | `/content/${id}` | `/content/${contentId}` | ✅ |
| 获取用户内容 | `/content/user-contents/${userId}` | `/content/user-contents/${userId}` | ✅ |
| 点赞 | `/like/add` | `/like/add` | ✅ |
| 取消点赞 | `/like/remove` | `/like/remove` | ✅ |
| 检查点赞 | `/like/check` | `/like/check` | ✅ |
| 获取点赞数 | `/like/count` | `/like/count` | ✅ |
| 收藏 | `/favorite/add` | `/favorite/add` | ✅ |
| 取消收藏 | `/favorite/remove` | `/favorite/remove` | ✅ |
| 检查收藏 | `/favorite/check` | `/favorite/check` | ✅ |
| 获取收藏数 | `/favorite/count` | `/favorite/count` | ✅ |
| 批量检查状态 | `/content/status/batch` | `/content/status/batch` | ✅ |

## 注意事项

1. **createContent 参数兼容性**
   - 支持字符串：`createContent('文本内容')`
   - 支持对象：`createContent({ text, images, contentType })`

2. **批量检查优化**
   - 使用 `/content/status/batch` 接口，一次性获取点赞和收藏状态
   - 比多次单独请求更高效

3. **API 基础地址**
   - H5: `http://localhost:8080/api` (通过 Vite 代理)
   - App: `http://192.168.0.105:7070/api` (直接连接后端)

## 测试建议

1. 测试所有 CRUD 操作（创建、读取、更新、删除）
2. 测试点赞和收藏功能
3. 测试批量检查功能
4. 测试用户相关操作
5. 测试消息和私信功能

