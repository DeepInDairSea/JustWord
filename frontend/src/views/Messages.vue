<template>
  <div class="messages-page">
    <div class="page-header">
      <h2>私信 · 消息中心</h2>
    </div>
    
    <div class="messages-layout">
      <!-- 会话列表 -->
      <aside class="conversation-list" v-loading="loadingConversations">
        <div
          v-for="conv in conversations"
          :key="conv.id"
          :class="['conversation-item', { active: conv.otherUserId === selectedOtherUserId }]"
          @click="selectConversation(conv)"
        >
          <el-avatar :src="getUserAvatar(conv.otherUserId)" :size="40" />
          <div class="conv-main">
            <div class="conv-top-row">
              <span class="name">{{ getUserName(conv.otherUserId) }}</span>
              <span class="time" v-if="conv.lastMessageTime">{{ formatTime(conv.lastMessageTime) }}</span>
            </div>
            <div class="conv-bottom-row">
              <span class="preview">{{ conv.lastMessageContent || '现在开始聊天吧~' }}</span>
              <el-badge
                v-if="conv.unreadCount > 0"
                :value="conv.unreadCount"
                class="unread-badge"
              />
            </div>
          </div>
        </div>
        <el-empty
          v-if="!loadingConversations && conversations.length === 0"
          description="还没有私信，去找人聊聊吧~"
        />
      </aside>

      <!-- 聊天面板 -->
      <section class="chat-panel" v-if="selectedOtherUserId">
        <header class="chat-header">
          <div class="left">
            <el-avatar :src="getUserAvatar(selectedOtherUserId)" :size="40" />
            <div class="info">
              <div class="name">{{ getUserName(selectedOtherUserId) }}</div>
              <div class="username">@{{ getUserUsername(selectedOtherUserId) }}</div>
            </div>
          </div>
        </header>

        <div class="chat-body" v-loading="loadingMessages">
          <div class="chat-messages">
            <div
        v-for="msg in messages"
        :key="msg.id"
              :class="['chat-item', msg.senderId === userStore.user?.id ? 'from-me' : 'from-other']"
            >
              <div class="bubble">
                <div class="text">{{ msg.content }}</div>
                <div class="time">{{ formatTime(msg.createTime) }}</div>
              </div>
            </div>
            <el-empty
              v-if="!loadingMessages && messages.length === 0"
              description="现在开始聊天吧~"
            />
          </div>

          <div class="chat-input-area">
            <el-input
              v-model="inputText"
              type="textarea"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="发一条私信..."
              @keyup.enter.prevent="handleSend"
            />
            <div class="input-actions">
              <span class="tips">按 Enter 发送，Shift+Enter 换行</span>
              <el-button type="primary" :loading="sending" @click="handleSend">发送</el-button>
            </div>
          </div>
        </div>
      </section>

      <section class="chat-panel empty" v-else>
        <el-empty description="选择左侧的用户开始聊天" />
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getPrivateConversations, getConversationMessages, sendPrivateMessage, type Conversation, type Message } from '@/api/message'
import { useUserStore } from '@/stores/user'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { getWebSocketClient } from '@/utils/websocket'

const userStore = useUserStore()
const route = useRoute()
const wsClient = getWebSocketClient()

const conversations = ref<Conversation[]>([])
const loadingConversations = ref(false)
const selectedOtherUserId = ref<number | null>(null)

const messages = ref<Message[]>([])
const loadingMessages = ref(false)
const inputText = ref('')
const sending = ref(false)

const loadConversations = async (preferUserId?: number | null) => {
  loadingConversations.value = true
  try {
    const res = await getPrivateConversations(30)
    const data: any = (res.data as any)?.data ?? res.data
    // 加载真实会话（移除所有虚拟会话，ID为负数的）
    const realConversations = Array.isArray(data) ? data : []
    conversations.value = realConversations

    // 批量加载对方用户资料
    const otherIds = [...new Set(conversations.value.map(c => c.otherUserId).filter(id => !!id))]
    if (otherIds.length > 0) {
      globalUserBatchLoader.addUsers(otherIds)
    }

    // 选择默认会话：优先路由参数，然后最近一条
    const initialId = preferUserId || Number(route.query.userId || 0) || null
    let targetId: number | null = null
    if (initialId) {
      // 优先选择路由参数指定的用户，无论是否有会话
      targetId = initialId
      // 如果该用户不在会话列表中，创建一个虚拟会话项并加载其用户信息
      if (!conversations.value.some(c => c.otherUserId === initialId)) {
        globalUserBatchLoader.addUsers([initialId])
        // 创建虚拟会话项，用于在列表中显示
        const virtualConversation: Conversation = {
          id: -initialId, // 使用负数作为虚拟会话的ID，避免与真实会话冲突
          userId: userStore.user?.id || 0,
          otherUserId: initialId,
          lastMessageTime: new Date().toISOString(), // 使用当前时间，确保排在前面
          unreadCount: 0,
          lastMessageContent: undefined
        }
        // 将虚拟会话添加到列表开头
        conversations.value.unshift(virtualConversation)
      }
    } else if (conversations.value.length > 0) {
      // 没有路由参数时，选择最近一条会话
      targetId = conversations.value[0].otherUserId
    }
    if (targetId) {
      await selectConversationByUser(targetId)
    }
  } catch (e) {
    ElMessage.error('加载会话列表失败')
  } finally {
    loadingConversations.value = false
  }
}

const selectConversationByUser = async (otherUserId: number) => {
  selectedOtherUserId.value = otherUserId
  // 确保加载用户信息
  if (otherUserId) {
    globalUserBatchLoader.addUsers([otherUserId])
  }
  await loadMessages(otherUserId)
}

const selectConversation = async (conv: Conversation) => {
  await selectConversationByUser(conv.otherUserId)
}

const loadMessages = async (otherUserId: number) => {
  loadingMessages.value = true
  try {
    const res = await getConversationMessages(otherUserId, 50)
    const data: any = (res.data as any)?.data ?? res.data
    // 后端按时间倒序，我们这里翻转成从旧到新显示
    messages.value = Array.isArray(data) ? [...data].reverse() : []
  } catch (e) {
    ElMessage.error('加载聊天记录失败')
  } finally {
    loadingMessages.value = false
  }
}

const handleSend = async () => {
  if (!inputText.value.trim()) return
  if (!selectedOtherUserId.value) return
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  const content = inputText.value.trim()
  sending.value = true
  try {
    const res = await sendPrivateMessage({
      receiverId: selectedOtherUserId.value,
      content,
      messageType: 'text'
    })
    const msg: any = (res.data as any)?.data ?? res.data
    if (msg) {
      // 检查是否已存在（避免 WebSocket 重复添加）
      const exists = messages.value.some(m => 
        m.id === msg.id || 
        (m.senderId === msg.senderId && 
         m.content === msg.content &&
         Math.abs(new Date(m.createTime).getTime() - new Date(msg.createTime).getTime()) < 1000)
      )
      if (!exists) {
        messages.value.push(msg)
      }
      inputText.value = ''
      // 发送成功后，重新加载会话列表以确保新会话被创建
      await loadConversations(selectedOtherUserId.value)
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '发送失败')
    console.error('发送私信失败:', e)
  } finally {
    sending.value = false
  }
}

const getUserName = (userId: number) => {
  const profile = globalUserBatchLoader.getUser(userId)
  return profile?.nickname || profile?.username || `用户${userId}`
}

const getUserUsername = (userId: number) => {
  const profile = globalUserBatchLoader.getUser(userId)
  return profile?.username || `user_${userId}`
}

const getUserAvatar = (userId: number) => {
  const profile = globalUserBatchLoader.getUser(userId)
  return profile?.avatar || 'https://via.placeholder.com/40'
}

const formatTime = (time?: string) => {
  if (!time) return ''
    const date = new Date(time)
  if (Number.isNaN(date.getTime())) return ''
    const now = new Date()
    const diff = now.getTime() - date.getTime()
    const minutes = Math.floor(diff / 60000)
    const hours = Math.floor(diff / 3600000)
    const days = Math.floor(diff / 86400000)
    if (minutes < 1) return '刚刚'
    if (minutes < 60) return `${minutes}分钟前`
    if (hours < 24) return `${hours}小时前`
    if (days < 7) return `${days}天前`
    return date.toLocaleDateString('zh-CN')
}

// WebSocket 消息处理
const handleWebSocketMessage = (message: Message) => {
  // 只处理当前选中会话的消息
  if (!selectedOtherUserId.value) return
  
  // 检查消息是否属于当前会话
  const isCurrentConversation = 
    (message.senderId === selectedOtherUserId.value && message.receiverId === userStore.user?.id) ||
    (message.receiverId === selectedOtherUserId.value && message.senderId === userStore.user?.id)
  
  if (!isCurrentConversation) return
  
  // 检查是否已存在（避免重复添加）
  const exists = messages.value.some(m => 
    m.id === message.id || 
    (m.senderId === message.senderId && 
     m.content === message.content &&
     Math.abs(new Date(m.createTime).getTime() - new Date(message.createTime).getTime()) < 1000)
  )
  
  if (!exists) {
    messages.value.push(message)
    // 批量加载发送者的用户资料
    if (message.senderId) {
      globalUserBatchLoader.addUsers([message.senderId])
    }
  }
}

// 监听路由参数变化，当从个人界面跳转过来时自动切换会话
watch(
  () => route.query.userId,
  async (newUserId, oldUserId) => {
    // 只有当路由参数真正变化时才切换
    if (newUserId && newUserId !== oldUserId) {
      const userId = Number(newUserId)
      if (userId && userId !== selectedOtherUserId.value) {
        // 如果该用户不在会话列表中，创建虚拟会话项
        const exists = conversations.value.some(c => c.otherUserId === userId)
        if (!exists) {
          globalUserBatchLoader.addUsers([userId])
          const virtualConversation: Conversation = {
            id: -userId, // 使用负数作为虚拟会话的ID
            userId: userStore.user?.id || 0,
            otherUserId: userId,
            lastMessageTime: new Date().toISOString(),
            unreadCount: 0,
            lastMessageContent: undefined
          }
          conversations.value.unshift(virtualConversation)
        }
        // 直接选择该用户，无论是否有会话
        await selectConversationByUser(userId)
      }
    }
  },
  { immediate: false } // 不在初始化时触发，避免与 onMounted 重复
)

onMounted(() => {
  loadConversations()
  // 监听 WebSocket 消息
  wsClient.on('message', handleWebSocketMessage)
})

onBeforeUnmount(() => {
  // 移除 WebSocket 监听器
  wsClient.off('message')
})
</script>

<style scoped lang="scss">
.messages-page {
  max-width: 1100px;
  margin: 0 auto;
  padding: 24px 16px;
  background: var(--tw-bg);
  min-height: 100vh;
}

.page-header {
  margin-bottom: 20px;
  
  h2 {
    font-size: 24px;
    font-weight: 700;
    color: var(--tw-text);
  }
}

.messages-layout {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 16px;
}

.conversation-list {
  border-radius: 16px;
  border: 1px solid var(--tw-border);
  background: var(--tw-bg-elevated);
  padding: 8px 0;
  max-height: calc(100vh - 140px);
  overflow-y: auto;
}

.conversation-item {
  display: flex;
  gap: 10px;
  padding: 10px 14px;
  cursor: pointer;
  transition: background 0.2s;
  border-radius: 12px; // 添加圆角
  margin: 2px 8px; // 添加左右边距，让圆角效果更明显
  
  &:hover {
    background: var(--tw-hover-bg);
  }

  &.active {
    background: rgba(37, 99, 235, 0.18);
    border-radius: 12px; // 选中状态也使用圆角
  }

  // 头像使用外侧框的圆角，使其更和谐
  :deep(.el-avatar) {
    border-radius: 12px; // 与外侧框的圆角风格一致
  }

  .conv-main {
    flex: 1;
    min-width: 0;
  }

  .conv-top-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 4px;

    .name {
      font-weight: 600;
      color: var(--tw-text);
      font-size: 14px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .time {
      font-size: 11px;
      color: var(--tw-text-secondary);
      flex-shrink: 0;
      margin-left: 8px;
    }
  }

  .conv-bottom-row {
    display: flex;
    justify-content: space-between;
    align-items: center;
    gap: 6px;

    .preview {
      font-size: 13px;
      color: var(--tw-text-secondary);
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
      flex: 1;
    }
  }
}

.unread-badge {
  flex-shrink: 0;
}

.chat-panel {
  border-radius: 16px;
  border: 1px solid var(--tw-border);
  background: var(--tw-bg-elevated);
  display: flex;
  flex-direction: column;
  height: calc(100vh - 200px); // 固定高度，根据视口高度计算
  max-height: 800px; // 最大高度限制
  min-height: 600px; // 最小高度

  &.empty {
    align-items: center;
    justify-content: center;
  }
}

.chat-header {
  padding: 12px 16px;
  border-bottom: 1px solid var(--tw-border);
  display: flex;
  align-items: center;

  .left {
    display: flex;
    align-items: center;
    gap: 10px;
    
    // 聊天面板头部的头像也使用圆角
    :deep(.el-avatar) {
      border-radius: 12px; // 与外侧框的圆角风格一致
    }
  }

  .info {
    .name {
    font-weight: 600;
    color: var(--tw-text);
  }
  
    .username {
    font-size: 12px;
    color: var(--tw-text-secondary);
  }
}
}

.chat-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0; // 确保 flex 子元素可以正确收缩
  overflow: hidden; // 防止整体溢出
}

.chat-messages {
  flex: 1;
  padding: 10px 16px;
  overflow-y: auto;
  overflow-x: hidden;
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 0; // 确保可以正确滚动
}

.chat-item {
  display: flex;

  &.from-me {
    justify-content: flex-end;
  }

  &.from-other {
    justify-content: flex-start;
  }

  .bubble {
    max-width: 72%;
    padding: 8px 10px;
    border-radius: 14px;
    background: var(--tw-bg);
  color: var(--tw-text);
    font-size: 13px;

    .time {
      margin-top: 4px;
      font-size: 11px;
      color: var(--tw-text-secondary);
      text-align: right;
    }
  }

  &.from-me .bubble {
    background: linear-gradient(135deg, #2563eb, #1d4ed8);
    color: #f9fafb;
  }
}

.chat-input-area {
  border-top: 1px solid var(--tw-border);
  padding: 8px 16px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  flex-shrink: 0; // 输入框区域不收缩，保持固定大小
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: var(--tw-text-secondary);
}
</style>
