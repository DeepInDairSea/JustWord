# 私信功能实现方案

## 📋 架构概述

基于你现有的基础设施，采用**成熟的 WebSocket + MySQL + Redis + MQ 异步持久化**方案：

- **MySQL**：存储消息和会话列表（持久化）
- **Redis**：缓存最近3小时的消息（快速拉取）
- **WebSocket**：实时推送新消息
- **RabbitMQ**：异步持久化消息到数据库（避免阻塞）

---

## 🗄️ 数据库设计

### 1. 新增表：`conversation_list`（会话列表）

**作用**：快速展示"最近聊天的人"，避免每次都要查询 `messages` 表。

**字段说明**：
- `user_id` + `other_user_id`：唯一索引，标识一个会话
- `last_message_content`：冗余字段，用于快速展示最后一条消息
- `unread_count`：未读消息数
- `is_deleted`：软删除标记

**索引**：
- `(user_id, is_deleted, last_message_time DESC)`：用于快速获取用户的会话列表

### 2. 现有表：`messages`（消息表）

**优化建议**：
- 确保有索引：`(sender_id, receiver_id, create_time DESC)` 用于查询会话历史
- 确保有索引：`(receiver_id, status, create_time DESC)` 用于查询未读消息

---

## 🔴 Redis 缓存策略

### 缓存设计

#### 1. **最近消息缓存（3小时 TTL）**

**Key 设计**：
```
justword:message:user:{userId}  -> List<Message>
```

**策略**：
- 发送消息时：同时写入发送者和接收者的 Redis List
- 限制长度：每个用户最多保留最近 100 条消息
- TTL：3 小时（过期后从 MySQL 查询）

**优点**：
- 快速拉取最近消息，无需查库
- 自动过期，避免内存无限增长

#### 2. **会话列表缓存（可选优化）**

**Key 设计**：
```
justword:conversation:list:{userId}  -> List<Conversation>
```

**策略**：
- 缓存用户的会话列表（最多 20 个）
- TTL：30 分钟
- 更新时机：发送/接收消息时更新缓存

**使用场景**：
- 用户主页展示"最近聊天的人"
- 如果缓存命中，直接返回；否则查 MySQL

---

## 📡 API 接口

### 1. 发送私信
```
POST /message/private/send
Headers: X-User-Id: {senderId}
Body: {
  "receiverId": 123,
  "content": "你好",
  "messageType": "text"
}
```

**流程**：
1. 写入 Redis（发送者和接收者的消息列表）
2. 异步 MQ 持久化到 MySQL
3. 更新会话列表（双方）
4. 通过 WebSocket 推送给接收者

### 2. 获取会话列表
```
GET /message/private/conversations?limit=20
Headers: X-User-Id: {userId}
```

**返回**：按最后消息时间倒序的会话列表

### 3. 获取消息历史
```
GET /message/private/history?otherUserId=123&limit=50
Headers: X-User-Id: {userId}
```

**流程**：
1. 先查 Redis（最近3小时的消息）
2. 如果不够，再从 MySQL 查询更早的消息
3. 清零未读数

### 4. 标记已读
```
POST /message/private/mark-read?otherUserId=123
Headers: X-User-Id: {userId}
Body: {
  "messageIds": [1, 2, 3]
}
```

---

## 🚀 实现步骤

### Step 1: 执行 SQL
```bash
# 执行 sql/private_message_tables.sql
mysql -u root -p your_database < sql/private_message_tables.sql
```

### Step 2: 后端代码已就绪
- ✅ `Conversation` 实体
- ✅ `ConversationMapper` 和 XML
- ✅ `ConversationService` 实现
- ✅ `PrivateMessageController` 接口
- ✅ `MessageServiceImpl` 已集成会话列表更新

### Step 3: 前端集成（示例）

在用户主页添加"私信"按钮：

```vue
<template>
  <div class="user-profile">
    <!-- 现有内容 -->
    
    <!-- 私信按钮 -->
    <el-button 
      v-if="!isSelf && userStore.isLoggedIn"
      @click="openPrivateMessage"
      type="primary"
    >
      私信
    </el-button>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { sendPrivateMessage, getConversationList } from '@/api/privateMessage'

const openPrivateMessage = async () => {
  // 打开私信对话框
  // 调用 getConversationList 获取会话列表
  // 调用 getMessageHistory 获取消息历史
  // 通过 WebSocket 监听新消息
}
</script>
```

---

## ✅ 优势总结

1. **性能优化**：
   - Redis 缓存最近消息，快速拉取
   - 会话列表表避免频繁 JOIN 查询
   - 异步持久化，不阻塞发送流程

2. **可扩展性**：
   - 支持未来扩展（群聊、文件消息等）
   - Redis 可以水平扩展
   - MySQL 可以分表（按时间或用户ID）

3. **用户体验**：
   - WebSocket 实时推送
   - 未读数实时更新
   - 消息历史快速加载

---

## 🔧 后续优化建议

1. **消息分页**：如果消息历史很长，支持游标分页（cursor-based pagination）
2. **消息搜索**：集成 ES，支持全文搜索历史消息
3. **消息撤回**：添加 `is_deleted` 字段，支持撤回功能
4. **消息已读回执**：WebSocket 推送已读状态
5. **离线消息**：用户上线时批量推送离线期间的消息

