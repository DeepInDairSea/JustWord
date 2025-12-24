<template>
  <!-- 搜索与筛选 -->
  <div 
    class="search-filter-section side-card" 
    :class="{ 'is-expanded': searchExpanded }"
    @click="handleSearchSectionClick"
    @focusout="handleSearchSectionBlur"
  >
    <div class="search-box">
      <el-input
        v-model="searchKeyword"
        :placeholder="searchExpanded ? '搜索内容...' : '点击我搜索只言'"
        clearable
        @clear="handleClear"
        @keyup.enter="confirmSearch"
        @focus="expandSearch"
        ref="searchInputRef"
      >
        <template #prefix>
          <el-icon><Search /></el-icon>
        </template>
        <template #append>
          <el-button class="confirm-btn" type="danger" @click="confirmSearch">搜索</el-button>
        </template>
      </el-input>
    </div>

    <transition name="filter-slide">
      <div v-show="searchExpanded" class="filter-controls">
        <el-select
          v-model="filterType"
          placeholder="内容类型"
          clearable
          @change="handleFilterChange"
        >
          <el-option label="全部类型" value="" />
          <el-option label="文字" value="text" />
          <el-option label="图片" value="image" />
          <el-option label="视频" value="video" />
        </el-select>

        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          @change="handleFilterChange"
        />

        <el-select
          v-model="sortBy"
          placeholder="排序方式"
          @change="handleFilterChange"
        >
          <el-option label="最新发布" value="createTime_desc" />
          <el-option label="最早发布" value="createTime_asc" />
          <el-option label="热度最高" value="viewCount_desc" />
          <el-option label="点赞最多" value="likeCount_desc" />
        </el-select>
      </div>
    </transition>
  </div>

  <!-- 发布模块 -->
  <div 
    class="compose-panel side-card" 
    :class="{ 'is-expanded': composeExpanded }" 
    ref="composePanelRef"
    @click="handleComposeSectionClick"
    @focusout="handleComposeBlur"
  >
    <div v-if="!composeExpanded" class="compose-collapsed-view" @click="expandCompose">
      <el-input
        placeholder="写点什么..."
        readonly
      >
        <template #prefix>
          <el-icon><Plus /></el-icon>
        </template>
      </el-input>
    </div>

    <div v-else class="compose-expanded-view">
      <div class="compose-header">
        <h3>只言 - 随时记下灵感</h3>
      </div>
      <template v-if="userStore.isLoggedIn">
        <el-input
          v-model="newContentText"
          type="textarea"
          :rows="8"
          maxlength="500"
          show-word-limit
          placeholder="写点什么..."
          ref="composeTextareaRef"
          @focus="expandCompose"
        />
        <div class="compose-actions">
          <el-button
            class="publish-btn"
            :loading="posting"
            :disabled="!newContentText.trim()"
            @click.stop="submitContent"
          >
            发布
          </el-button>
        </div>
      </template>
      <template v-else>
        <p class="compose-tip">登录后即可在此快速发布灵感。</p>
        <el-button type="primary" @click="router.push('/login')">立即登录</el-button>
      </template>
    </div>
  </div>

  <!-- 只言大厅聊天框 -->
  <div class="chat-hall-panel side-card" :class="{ 'is-collapsed': isChatHallCollapsed }">
    <div class="panel-header">
      <div>
        <h3>只言大厅</h3>
        <p v-if="!isChatHallCollapsed">实时聊天交流</p>
        <p v-else class="collapsed-hint">收纳中（显示最新 {{ COLLAPSED_MESSAGE_COUNT }} 条）</p>
      </div>
      <div class="header-actions-group">
        <el-button 
          class="refresh-btn" 
          :icon="Refresh" 
          circle 
          size="small"
          @click="refreshMessages"
          :loading="refreshingMessages"
        />
      </div>
    </div>
    <div class="chat-messages" ref="chatMessagesRef" @wheel.stop :class="{ 'is-collapsed': isChatHallCollapsed }">
      <div v-if="displayedMessages.length === 0" class="empty-chat">
        <p>暂无消息，快来发言吧~</p>
      </div>
      <div 
        v-for="msg in displayedMessages" 
        :key="`msg-${msg.id}-${msg.createTime}`" 
        class="chat-message"
        :class="{ 'is-own': msg.senderId === userStore.user?.id }"
      >
        <el-avatar 
          v-if="msg.senderId !== userStore.user?.id"
          :src="msg.senderAvatar" 
          :size="32" 
        />
        <div class="message-content">
          <div class="message-header sender-row">
            <span class="sender-name">{{ getSenderName(msg) }}</span>
            <FollowBadge
              v-if="msg.senderId && userStore.user?.id !== msg.senderId"
              :user-id="msg.senderId"
            />
            <span class="message-time">{{ formatMessageTime(msg.createTime) }}</span>
          </div>
          <div class="message-text">
            <span v-if="msg.mentionsMe" class="mention-badge">提到你</span>
            <span v-html="highlightMentions(msg.content)"></span>
          </div>
        </div>
        <el-avatar 
          v-if="msg.senderId === userStore.user?.id"
          :src="userStore.user?.avatar" 
          :size="32" 
        />
      </div>
    </div>
    <transition name="chat-input-slide">
      <div v-show="!isChatHallCollapsed" class="chat-input-area">
        <div class="chat-input-wrapper">
          <div class="chat-input-highlight" v-html="highlightMentionsForInput(chatInputText)"></div>
          <el-input
            v-model="chatInputText"
            type="textarea"
            :rows="2"
            placeholder="输入消息..."
            maxlength="200"
            show-word-limit
            @input="handleChatInput"
            @keyup.enter.ctrl="sendChatMessage"
            @keyup.enter.exact.prevent="sendChatMessage"
          />
          <MentionSuggestions
            :visible="mentionVisible"
            :suggestions="mentionSuggestions"
            :loading="mentionLoading"
            @select="handleMentionSelect"
          />
        </div>
        <div class="chat-actions">
          <el-button 
            type="primary" 
            :disabled="!chatInputText.trim() || !userStore.isLoggedIn"
            @click="sendChatMessage"
            :loading="sendingMessage"
          >
            发送
          </el-button>
          <span v-if="!wsConnected && userStore.isLoggedIn" class="connection-status">
            (离线模式)
          </span>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { createContent } from '@/api/content'
import { getWebSocketClient } from '@/utils/websocket'
import { getUnreceivedMessages, sendMessage as sendMessageApi } from '@/api/message'
import type { Message } from '@/api/message'
import FollowBadge from '@/components/common/FollowBadge.vue'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { searchUsers } from '@/api/user'
import type { User } from '@/types/user'
import MentionSuggestions from '@/components/home/MentionSuggestions.vue'

const userStore = useUserStore()
const router = useRouter()

// --- Emits --- 
const emit = defineEmits(['search', 'content-posted'])

// --- 搜索与筛选 ---
const searchKeyword = ref('')
const filterType = ref('')
const dateRange = ref<[Date, Date] | null>(null)
const sortBy = ref('createTime_desc')
const searchExpanded = ref(false)
const searchInputRef = ref()
let searchBlurTimer: number | undefined

const buildQueryParams = () => {
  const params: Record<string, any> = {}
  if (searchKeyword.value) params.keyword = searchKeyword.value
  if (filterType.value) params.type = filterType.value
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

const expandSearch = () => {
  searchExpanded.value = true
  if (searchBlurTimer !== undefined) clearTimeout(searchBlurTimer)
}

const collapseSearch = () => {
  if (!searchKeyword.value.trim() && !filterType.value && !dateRange.value && sortBy.value === 'createTime_desc') {
    searchExpanded.value = false
  }
}

const handleSearchSectionClick = (event: MouseEvent) => {
  const target = event.target as HTMLElement
  if (target.closest('.search-box') || target.closest('.filter-controls')) {
    expandSearch()
  }
}

const handleSearchSectionBlur = (event: FocusEvent) => {
  searchBlurTimer = window.setTimeout(() => {
    const relatedTarget = event.relatedTarget as HTMLElement
    if (!relatedTarget || !relatedTarget.closest('.search-filter-section')) {
      collapseSearch()
    }
  }, 200)
}

const handleClear = () => {
  searchKeyword.value = ''
  emit('search', buildQueryParams())
  nextTick(collapseSearch)
}

const confirmSearch = () => {
  expandSearch()
  emit('search', buildQueryParams())
}

const handleFilterChange = () => {
  expandSearch()
  emit('search', buildQueryParams())
}

// --- 发布模块 ---
const newContentText = ref('')
const posting = ref(false)
const composeExpanded = ref(false)
const composeTextareaRef = ref()
const composePanelRef = ref<HTMLElement>()
let composeBlurTimer: number | undefined

const expandCompose = () => {
  composeExpanded.value = true
  if (composeBlurTimer !== undefined) clearTimeout(composeBlurTimer)
  nextTick(() => {
    composeTextareaRef.value?.focus()
  })
}

const collapseCompose = () => {
  // 只有当输入框为空时才折叠
  if (!newContentText.value.trim()) {
    composeExpanded.value = false
  }
}

const handleComposeSectionClick = (event: MouseEvent) => {
  const target = event.target as HTMLElement
  if (target.closest('.compose-collapsed-view') || target.closest('.compose-expanded-view')) {
    expandCompose()
  }
}

const handleComposeBlur = (event: FocusEvent) => {
  composeBlurTimer = window.setTimeout(() => {
    const relatedTarget = event.relatedTarget as HTMLElement
    if (!relatedTarget || !relatedTarget.closest('.compose-panel')) {
      collapseCompose()
    }
  }, 200)
}

const submitContent = async () => {
  if (!newContentText.value.trim()) return
  posting.value = true
  try {
    await createContent(newContentText.value.trim())
    ElMessage.success('发布成功')
    newContentText.value = ''
    composeExpanded.value = false // 发布后折叠
    emit('content-posted')
  } catch (error) {
    ElMessage.error('发布失败，请稍后再试')
  } finally {
    posting.value = false
  }
}

// --- 只言大厅 ---
interface ChatMessage extends Message {
  isPrivate?: boolean
  privateLabel?: string
  mentionsMe?: boolean // 是否提到了当前用户
}

const chatMessages = ref<ChatMessage[]>([])
const chatInputText = ref('')
const sendingMessage = ref(false)
const refreshingMessages = ref(false)
const wsConnected = ref(false)
const chatMessagesRef = ref<HTMLElement>()
const wsClient = getWebSocketClient()
const mentionVisible = ref(false)
const mentionSuggestions = ref<User[]>([])
const mentionLoading = ref(false)
let mentionFetchTimer: number | undefined

// 折叠时显示的消息数量
const COLLAPSED_MESSAGE_COUNT = 3
const MAX_MESSAGE_COUNT = 100 // 最多保留 100 条消息

// 计算只言大厅是否应该折叠（当搜索或发布展开时折叠）
const isChatHallCollapsed = computed(() => {
  return searchExpanded.value || composeExpanded.value
})

// 计算要显示的消息列表（折叠时只显示最新的几条）
const displayedMessages = computed(() => {
  if (isChatHallCollapsed.value) {
    // 折叠时只显示最新的几条消息
    return chatMessages.value.slice(-COLLAPSED_MESSAGE_COUNT)
  }
  // 展开时显示所有消息
  return chatMessages.value
})

// 检测消息中是否 @ 了当前用户（用于提示"提到你"）
const parseMentions = (content: string): number[] => {
  const mentions: number[] = []
  const myId = userStore.user?.id
  if (!myId) return mentions
  
  // 匹配 @数字 的模式
  const matches = content.match(/@(\d+)/g)
  if (matches) {
    matches.forEach(match => {
      const userId = Number(match.substring(1))
      if (!Number.isNaN(userId) && userId === myId) {
        mentions.push(userId)
      }
    })
  }
  return mentions
}

// 大厅消息：只显示大厅消息（receiverId === 0 或 null），不显示私信
const shouldDisplayMessage = (message: Message) => {
  // 只显示大厅消息，私信不在大厅中显示
  return !message.receiverId || message.receiverId === 0
}

const enrichMessage = (message: Message): ChatMessage => {
  // 大厅消息不再标记为私信
  const mentions = parseMentions(message.content || '')
  return {
    ...message,
    isPrivate: false, // 大厅中不显示私信
    privateLabel: undefined,
    mentionsMe: mentions.length > 0 // 标记是否提到了当前用户
  }
}

const sendChatMessage = async () => {
  if (!chatInputText.value.trim() || !userStore.isLoggedIn || !userStore.user?.id) {
    ElMessage.warning('请先登录')
    return
  }

  sendingMessage.value = true
  const content = chatInputText.value.trim()
  chatInputText.value = ''
  mentionVisible.value = false

  // 大厅消息：receiverId 固定为 0，@ 不作为私信处理
  const receiverId = 0

  try {
    if (wsConnected.value) {
      // WebSocket 模式：发送大厅消息
      const success = wsClient.sendMessage(receiverId, content, 'text')

      if (success) {
        // 大厅消息：立即在本地添加（乐观更新）
        const tempMessage: Message = {
          id: Date.now(), // 临时ID
          senderId: userStore.user!.id,
          senderNickname: userStore.user!.nickname || '我',
          senderAvatar: userStore.user!.avatar,
          receiverId: 0,
          content: content,
          messageType: 'text',
          status: 'sent',
          createTime: new Date().toISOString()
        }
        
        chatMessages.value.push(enrichMessage(tempMessage))
        
        // 限制消息数量
        if (chatMessages.value.length > MAX_MESSAGE_COUNT) {
          chatMessages.value = chatMessages.value.slice(-MAX_MESSAGE_COUNT)
        }
        
        scrollToBottom()
      }
    } else {
      // 离线模式：使用 REST API
      const resp = await sendMessageApi({ receiverId, content, messageType: 'text' })
      const message = (resp.data as any).data as Message
      
      chatMessages.value.push(enrichMessage({
        ...message,
        senderNickname: userStore.user?.nickname || '我',
        senderAvatar: userStore.user?.avatar
      }))
      
      // 限制消息数量
      if (chatMessages.value.length > MAX_MESSAGE_COUNT) {
        chatMessages.value = chatMessages.value.slice(-MAX_MESSAGE_COUNT)
      }
      
      scrollToBottom()
      
      // 尝试重连 WebSocket
      initWebSocket().catch(() => {})
    }
  } catch (error) {
    ElMessage.error('发送消息失败')
    chatInputText.value = content
  } finally {
    sendingMessage.value = false
  }
}

const refreshMessages = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  refreshingMessages.value = true
  try {
    const response = await getUnreceivedMessages()
    const payload = (response.data as any).data as Message[]
    if (payload && payload.length > 0) {
      // 每次刷新都以服务端返回为准，重建完整消息列表（避免因为本地去重导致"拉不到历史消息"）
      // 过滤掉无效消息：必须有 senderId 和 createTime
      const newMessages = payload
        .filter((m: Message) => {
          // 过滤无效消息：必须有发送者和创建时间
          if (!m.senderId || !m.createTime) {
            return false
          }
          return shouldDisplayMessage(m)
        })
        .map(enrichMessage)
      // 限制消息数量，只保留最近 100 条
      const limitedMessages = newMessages.length > MAX_MESSAGE_COUNT 
        ? newMessages.slice(-MAX_MESSAGE_COUNT) 
        : newMessages
      
      chatMessages.value = limitedMessages.sort(
        (a, b) => new Date(a.createTime).getTime() - new Date(b.createTime).getTime()
      )
      
      // 批量加载消息发送者的用户资料（包含关注状态）
      const senderIds = [...new Set(chatMessages.value.map(m => m.senderId).filter(id => !!id))]
      if (senderIds.length > 0) {
        globalUserBatchLoader.addUsers(senderIds)
      }
      
      scrollToBottom()
      ElMessage.success(`共加载 ${limitedMessages.length} 条消息`)
    } else {
      ElMessage.info('暂无新消息')
    }
  } catch (error) {
    ElMessage.error('刷新消息失败')
  } finally {
    refreshingMessages.value = false
  }
}

const scrollToBottom = () => {
  nextTick(() => {
    if (chatMessagesRef.value) {
      chatMessagesRef.value.scrollTop = chatMessagesRef.value.scrollHeight
    }
  })
}

const getSenderName = (msg: ChatMessage) => {
  // 优先使用消息自带的昵称
  if (msg.senderNickname) return msg.senderNickname
  
  // 从批量加载的用户资料中获取
  if (msg.senderId) {
    const profile = globalUserBatchLoader.getUser(msg.senderId)
    if (profile?.nickname) return profile.nickname
  }
  
  // 兜底显示
  return msg.senderId ? `用户${msg.senderId}` : '匿名用户'
}

const formatMessageTime = (time: string | undefined) => {
  if (!time) return '时间未知'
  
  try {
  const date = new Date(time)
    if (isNaN(date.getTime())) return '时间格式错误'
    
  // 显示完整发送时间：YYYY/MM/DD HH:mm:ss
  return date.toLocaleString('zh-CN', {
    year: 'numeric',
    month: '2-digit',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false
  })
  } catch (e) {
    return '时间解析失败'
  }
}

const initWebSocket = async () => {
  if (!userStore.isLoggedIn || !userStore.user?.id) return
  try {
    const token = localStorage.getItem('accessToken') || ''
    await wsClient.connect(userStore.user.id, token)
    wsConnected.value = true
    wsClient.on('message', (message: Message) => {
      console.log('收到 WebSocket 消息:', message)
      
      // 过滤无效消息：必须有 senderId 和 createTime
      if (!message.senderId || !message.createTime) {
        console.log('消息无效，缺少必要字段，跳过')
        return
      }
      
      if (!shouldDisplayMessage(message)) {
        console.log('消息被过滤，不显示')
        return
      }
      
      // 优化去重逻辑：使用 content + senderId + createTime 组合判断
      // 因为临时ID（Date.now()）与后端返回的真实ID不同
      const isDuplicate = chatMessages.value.some(m => 
        m.senderId === message.senderId && 
        m.content === message.content &&
        Math.abs(new Date(m.createTime).getTime() - new Date(message.createTime).getTime()) < 1000 // 1秒内的相同消息视为重复
      )
      
      if (!isDuplicate) {
        console.log('添加新消息到列表，当前消息数:', chatMessages.value.length)
        chatMessages.value.push(enrichMessage(message))
        
        // 限制消息数量，只保留最近 100 条
        if (chatMessages.value.length > MAX_MESSAGE_COUNT) {
          chatMessages.value = chatMessages.value.slice(-MAX_MESSAGE_COUNT)
        }
        
        chatMessages.value.sort((a, b) => new Date(a.createTime).getTime() - new Date(b.createTime).getTime())
        
        // 批量加载新消息发送者的用户资料
        if (message.senderId) {
          globalUserBatchLoader.addUsers([message.senderId])
        }
        
        scrollToBottom()
      } else {
        console.log('消息重复，跳过。senderId:', message.senderId, 'content:', message.content)
      }
    })
    await refreshMessages()
  } catch (error) {
    console.error('WebSocket 连接失败:', error)
    wsConnected.value = false
  }
}

const handleChatInput = (value: string) => {
  // 匹配末尾 @ 或 @后跟字符（不含空格和第二个@）
  const match = value?.match(/@([^\s@]{0,20})$/)
  if (match) {
    const keyword = match[1] || ''
    scheduleMentionSearch(keyword)
  } else {
    hideMentionPanel()
  }
}

const scheduleMentionSearch = (keyword: string) => {
  if (mentionFetchTimer !== undefined) {
    clearTimeout(mentionFetchTimer)
  }
  mentionFetchTimer = window.setTimeout(() => fetchMentionSuggestions(keyword), 180)
}

const calcMentionLimit = () => {
  const width = window.innerWidth || 1200
  const per = Math.max(6, Math.ceil(width / 160))
  return Math.min(per * 2, 50)
}

const fetchMentionSuggestions = async (keyword: string) => {
  const trimmed = keyword.trim()
  mentionLoading.value = true
  try {
    const limit = calcMentionLimit()
    const resp = await searchUsers(trimmed || undefined, limit)
    const list = (resp.data as any).data || resp.data || []
    mentionSuggestions.value = list
    mentionVisible.value = list.length > 0
  } catch (error) {
    mentionSuggestions.value = []
    mentionVisible.value = false
  } finally {
    mentionLoading.value = false
  }
}

const hideMentionPanel = () => {
  mentionVisible.value = false
  mentionSuggestions.value = []
}

const handleMentionSelect = (user: User) => {
  chatInputText.value = chatInputText.value.replace(/@([^\s@]{0,20})$/, `@${user.nickname} `)
  hideMentionPanel()
}

const escapeHtml = (text: string) => {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;')
}

const highlightMentions = (content: string | undefined) => {
  if (!content) return ''
  const escaped = escapeHtml(content)
  return escaped.replace(/@([A-Za-z0-9_\u4e00-\u9fa5-]+)/g, '<span class="mention-highlight">@$1</span>')
}

const highlightMentionsForInput = (content: string) => {
  if (!content) return '&nbsp;'
  const escaped = escapeHtml(content)
  const withMentions = escaped.replace(/@([A-Za-z0-9_\u4e00-\u9fa5-]+)/g, '<span class="mention-highlight">@$1</span>')
  return withMentions.replace(/\n/g, '<br/>')
}

onMounted(async () => {
  await initWebSocket()
})

defineExpose({
  expandCompose
})

onBeforeUnmount(() => {
  // 注意：不要调用 off，否则其他组件实例的监听器也会被移除
  // wsClient.off('message')
  if (searchBlurTimer !== undefined) clearTimeout(searchBlurTimer)
  if (composeBlurTimer !== undefined) clearTimeout(composeBlurTimer)
  // 只在最后一个使用 WebSocket 的组件卸载时才断开连接
  // wsClient.disconnect()
})


</script>

<style scoped lang="scss">
.side-card {
  width: 100%;
  box-sizing: border-box;
  background: var(--tw-bg-elevated);
  border: 1px solid var(--tw-border);
  padding: 20px;
  border-radius: 16px;
  margin-bottom: 20px;

  &:last-child {
    margin-bottom: 0;
  }
}

/* 搜索与筛选 */
.search-filter-section {
  padding: 20px;
  transition: all 0.3s ease;
  cursor: pointer;

  &.is-expanded {
    cursor: default;
  }

  .search-box {
    margin-bottom: 0;
    transition: margin-bottom 0.3s ease;
  }

  &.is-expanded .search-box {
    margin-bottom: 10px;
  }

  .filter-controls {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
    overflow: hidden;
  }
}

.filter-slide-enter-active,
.filter-slide-leave-active {
  transition: all 0.3s ease;
  max-height: 200px;
  opacity: 1;
}

.filter-slide-enter-from,
.filter-slide-leave-to {
  max-height: 0;
  opacity: 0;
  margin-top: 0;
  margin-bottom: 0;
  padding-top: 0;
  padding-bottom: 0;
}

/* 发布模块 */
.compose-panel {
  transition: all 0.3s ease;
  cursor: pointer;

  .compose-header {
    margin-bottom: 12px;

    h3 {
      margin: 0;
      font-size: 18px;
      color: var(--tw-primary); // 使用主题蓝色
      transition: font-size 0.3s ease;
    }
  }
  
  &:not(.is-expanded) .compose-header h3 {
    font-size: 16px;
  }

  .compose-collapsed-view {
    .el-input__wrapper {
      cursor: pointer;
    }
  }

  // 输入框文字颜色根据主题变化
  :deep(.el-textarea__inner) {
    color: var(--tw-text) !important; // 暗黑主题白字，明亮主题黑字
  }
  
  :deep(.el-input__inner) {
    color: var(--tw-text) !important; // 暗黑主题白字，明亮主题黑字
  }

  .compose-tip {
    font-size: 14px;
    color: var(--tw-text-secondary); // 使用主题次要文字颜色
    margin-bottom: 16px;
  }

  .compose-actions {
    display: flex;
    gap: 10px;
    margin-top: 12px;
  }

  .publish-btn {
    flex: 1;
    background-color: var(--tw-primary);
    border-color: var(--tw-primary);
    color: #fff;
    
    &:hover {
      background-color: var(--tw-primary-hover);
      border-color: var(--tw-primary-hover);
    }
  }
}

/* 只言大厅 */
.chat-hall-panel {
  display: flex;
  flex-direction: column;
  height: 648px; /* 600px + 18px + 30px */
  transition: height 0.3s ease;

  &.is-collapsed {
    height: auto;
    min-height: 248px; /* 200px + 18px + 30px */
  }
}

.chat-hall-panel .panel-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: 12px;
  position: relative;

  h3 {
    margin: 0 0 8px 0;
    font-size: 18px;
    color: var(--tw-primary); // 使用主题蓝色
  }

  p {
    margin: 0;
    font-size: 13px;
    color: var(--tw-text-secondary); // 使用主题次要文字颜色
  }

  .collapsed-hint {
    font-size: 12px;
    color: var(--tw-text-secondary); // 使用主题次要文字颜色
    font-style: italic;
  }

  .header-actions-group {
    display: flex;
    gap: 8px;
    align-items: center;
  }
}

.chat-hall-panel .refresh-btn {
  border: none;
  background: transparent;
  color: var(--tw-primary); // 使用主题蓝色
  padding: 4px;
  
  &:hover {
    color: var(--tw-primary-hover);
  }
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 12px 0;
  margin-bottom: 12px;
  border-top: 1px solid var(--tw-border); // 使用主题边框颜色
  border-bottom: 1px solid var(--tw-border); // 使用主题边框颜色
  min-height: 0;
  transition: max-height 0.3s ease;

  &.is-collapsed {
    max-height: 248px; /* 200px + 18px + 30px */
    overflow-y: auto;
  }
}

.chat-message {
  display: flex;
  gap: 8px;
  margin-bottom: 16px;
  align-items: flex-start;
  justify-content: flex-start;
}

.chat-message.is-own {
  justify-content: flex-end;
}

.message-content {
  flex: 1;
  min-width: 0;
}

.chat-message.is-own .message-content {
  text-align: right;
}

.message-header {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 4px;
  font-size: 12px;
}

.chat-message.is-own .message-header {
  flex-direction: row-reverse;
}

.sender-name {
  font-weight: 600;
  color: #D32F2F;
}

.message-time {
  color: var(--tw-text-secondary); // 使用主题次要文字颜色
}

.message-text {
  background: #E3F2FD; /* 默认其他人浅蓝色气泡 */
  padding: 8px 12px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.5;
  color: #212121;
  word-break: break-word;
  display: inline-block;
  max-width: 100%;
  .mention-badge {
    display: inline-block;
    padding: 2px 8px;
    margin-right: 6px;
    border-radius: 999px;
    font-size: 11px;
    font-weight: 600;
    color: #fff;
    background: linear-gradient(135deg, #2563eb, #1d4ed8);
    vertical-align: middle;
  }
}

.chat-message.is-own .message-text {
  background: #E8F5E9; /* 自己浅绿色气泡 */
  color: #212121;
}

.chat-input-area {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.chat-input-wrapper {
  position: relative;
}

:deep(.mention-highlight) {
  color: #1976d2 !important;
  background: rgba(25, 118, 210, 0.12) !important;
  padding: 0 4px;
  border-radius: 6px;
  font-weight: 600;
  box-shadow: 0 0 0 1px rgba(25, 118, 210, 0.35);
}

.chat-input-highlight {
  position: absolute;
  inset: 0;
  padding: 8px 12px;
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--tw-text); // 根据主题变化
  pointer-events: none;
  font-size: 14px;
  line-height: 1.5;
  z-index: 1;
}

:deep(.el-textarea__inner) {
  position: relative;
  background-color: transparent !important;
  color: transparent !important;
  caret-color: var(--tw-text) !important; // 根据主题变化
  z-index: 2;
}

.chat-actions {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  gap: 8px;
}

.connection-status {
  font-size: 12px;
  color: var(--tw-text-secondary); // 使用主题次要文字颜色
}

/* 聊天输入区域过渡动画 */
.chat-input-slide-enter-active,
.chat-input-slide-leave-active {
  transition: all 0.3s ease;
  max-height: 200px;
  opacity: 1;
}

.chat-input-slide-enter-from,
.chat-input-slide-leave-to {
  max-height: 0;
  opacity: 0;
  margin-top: 0;
  margin-bottom: 0;
  padding-top: 0;
  padding-bottom: 0;
  overflow: hidden;
}
</style>
