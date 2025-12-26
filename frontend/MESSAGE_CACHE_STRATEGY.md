# 前端消息缓存策略优化方案

## 概述

本次优化为前端消息系统引入了**IndexedDB + localStorage + 内存缓存**的三层存储架构，提供更成熟的消息缓存和存储方案。

## 当前问题

### 1. 大厅消息（RightPanel.vue）
- ❌ 只存储在内存中，刷新页面后全部丢失
- ❌ 每次刷新都需要重新从服务器加载
- ❌ 没有离线消息支持
- ❌ 没有消息搜索功能

### 2. 私信消息（Messages.vue）
- ❌ 每次切换会话都重新从服务器加载
- ❌ 没有本地缓存，网络不好时体验差
- ❌ 没有离线消息支持

## 优化方案

### 三层存储架构

```
┌─────────────────────────────────────┐
│  内存缓存 (Memory)                   │
│  - 最快访问                          │
│  - 最多保留 100 条                   │
│  - 当前会话的消息                    │
└─────────────────────────────────────┘
           ↓ 溢出时
┌─────────────────────────────────────┐
│  localStorage                       │
│  - 快速访问                          │
│  - 最多保留 50 条                    │
│  - 最近的消息                        │
└─────────────────────────────────────┘
           ↓ 溢出时
┌─────────────────────────────────────┐
│  IndexedDB                          │
│  - 持久化存储                        │
│  - 最多保留 10000 条                 │
│  - 支持离线访问                      │
│  - 支持搜索                          │
└─────────────────────────────────────┘
```

### 核心特性

1. **智能缓存加载**
   - 优先从内存加载（最快）
   - 内存为空时从 localStorage 加载（快速）
   - localStorage 为空时从 IndexedDB 加载（持久化）
   - 最后才从服务器加载（最新数据）

2. **消息去重**
   - 基于消息 ID 去重（真实消息）
   - 基于内容 + 发送者 + 时间组合去重（临时消息）

3. **自动清理机制**
   - 内存缓存：超过 100 条自动清理旧消息
   - localStorage：超过 50 条自动清理旧消息
   - IndexedDB：超过 10000 条自动清理旧消息

4. **增量同步**
   - 新消息自动合并到缓存
   - 避免重复加载已有消息

## 使用方式

### 大厅消息缓存

```typescript
import { useHallMessageCache } from '@/composables/useMessageCache'

const { 
  addHallMessage,      // 添加单条消息
  addHallMessages,     // 批量添加消息
  loadHallMessages,    // 从缓存加载消息
  clearHallMessages,   // 清空缓存
  getHallMessages      // 获取内存中的消息（响应式）
} = useHallMessageCache()

// 添加新消息
await addHallMessage(newMessage)

// 从缓存加载（优先使用缓存）
const cachedMessages = await loadHallMessages()
if (cachedMessages.length > 0) {
  // 使用缓存的消息，然后增量同步新消息
  displayMessages(cachedMessages)
}
```

### 私信消息缓存

```typescript
import { usePrivateMessageCache } from '@/composables/useMessageCache'

const { 
  addPrivateMessage,      // 添加单条消息
  addPrivateMessages,      // 批量添加消息
  loadPrivateMessages,    // 从缓存加载消息
  clearPrivateMessages,   // 清空指定会话的缓存
  getPrivateMessages       // 获取指定会话的消息（响应式）
} = usePrivateMessageCache()

// 切换会话时，先加载缓存
const cachedMessages = await loadPrivateMessages(otherUserId)
if (cachedMessages.length > 0) {
  // 使用缓存的消息，然后增量同步新消息
  displayMessages(cachedMessages)
}

// 添加新消息
await addPrivateMessage(otherUserId, newMessage)
```

### 会话列表缓存

```typescript
import { useConversationCache } from '@/composables/useMessageCache'

const { 
  saveConversations,   // 保存会话列表
  loadConversations,   // 加载会话列表
  getConversations     // 获取会话列表（响应式）
} = useConversationCache()

// 保存会话列表
saveConversations(conversations)

// 加载会话列表（优先使用缓存）
const cachedConversations = loadConversations()
```

## 集成步骤

### 1. 初始化缓存系统

在 `main.ts` 或应用启动时：

```typescript
import { initMessageCache } from '@/composables/useMessageCache'

// 初始化消息缓存系统
initMessageCache()
```

### 2. 修改 RightPanel.vue

```typescript
import { useHallMessageCache } from '@/composables/useMessageCache'

const { addHallMessage, addHallMessages, loadHallMessages, getHallMessages } = useHallMessageCache()

// 组件挂载时，先加载缓存
onMounted(async () => {
  // 从缓存加载消息（快速显示）
  const cached = await loadHallMessages()
  if (cached.length > 0) {
    chatMessages.value = cached
  }
  
  // 然后从服务器同步新消息
  await refreshMessages()
})

// 收到新消息时，添加到缓存
wsClient.on('message', async (message) => {
  await addHallMessage(message)
  chatMessages.value.push(message)
})

// 刷新消息时，批量添加到缓存
const refreshMessages = async () => {
  const newMessages = await getUnreceivedMessages()
  await addHallMessages(newMessages)
  chatMessages.value = newMessages
}
```

### 3. 修改 Messages.vue

```typescript
import { usePrivateMessageCache } from '@/composables/useMessageCache'

const { addPrivateMessage, addPrivateMessages, loadPrivateMessages } = usePrivateMessageCache()

// 加载消息时，先使用缓存
const loadMessages = async (otherUserId: number) => {
  // 从缓存加载（快速显示）
  const cached = await loadPrivateMessages(otherUserId)
  if (cached.length > 0) {
    messages.value = cached
  }
  
  // 然后从服务器同步新消息
  const res = await getConversationMessages(otherUserId, 50)
  const newMessages = res.data
  await addPrivateMessages(otherUserId, newMessages)
  
  // 合并消息
  messages.value = mergeMessages(cached, newMessages)
}
```

## 优势

1. **性能优化**
   - 优先使用本地缓存，减少服务器请求
   - 快速显示历史消息，提升用户体验

2. **离线支持**
   - IndexedDB 支持离线访问
   - 网络断开时仍可查看历史消息

3. **数据持久化**
   - 刷新页面后消息不丢失
   - 支持消息搜索（IndexedDB）

4. **内存管理**
   - 自动清理旧消息，避免内存溢出
   - 三层存储，平衡性能和持久化

5. **用户体验**
   - 快速加载历史消息
   - 增量同步，避免重复加载
   - 消息去重，避免重复显示

## 配置参数

在 `useMessageCache.ts` 中可以调整：

```typescript
const MAX_MEMORY_MESSAGES = 100        // 内存缓存大小
const MAX_LOCALSTORAGE_MESSAGES = 50   // localStorage 缓存大小
const MAX_INDEXEDDB_MESSAGES = 10000   // IndexedDB 缓存大小
```

## 浏览器兼容性

- **IndexedDB**: 现代浏览器都支持（IE 10+）
- **localStorage**: 所有现代浏览器都支持
- **降级策略**: 如果 IndexedDB 不支持，自动降级到 localStorage + 内存缓存

## 注意事项

1. **存储空间**: IndexedDB 有存储限制（通常 50MB-1GB），需要定期清理
2. **隐私**: 消息存储在本地，注意用户隐私保护
3. **同步**: 缓存的消息可能与服务器不一致，需要定期同步
4. **清理**: 用户退出登录时，建议清理敏感消息的缓存

## 未来扩展

1. **消息搜索**: 基于 IndexedDB 实现本地消息搜索
2. **消息加密**: 敏感消息加密存储
3. **增量同步**: 只同步新消息，减少网络流量
4. **消息压缩**: 压缩存储，节省空间


