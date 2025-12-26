<template>
  <view class="messages-page">
    <!-- 顶部导航栏 -->
    <view class="top-bar">
      <view class="top-left">
        <view class="icon-btn" @click="showMenu">
          <image class="icon" src="/static/menu-icon.png" mode="aspectFit" />
          <view v-if="unreadMenuCount > 0" class="badge">{{ unreadMenuCount > 99 ? '99+' : unreadMenuCount }}</view>
        </view>
        <view class="icon-btn" @click="showNotifications">
          <image class="icon" src="/static/notification-icon.png" mode="aspectFit" />
          <view v-if="unreadNotificationCount > 0" class="badge">{{ unreadNotificationCount > 99 ? '99+' : unreadNotificationCount }}</view>
        </view>
      </view>
      <text class="title">消息</text>
      <view class="top-right">
        <view class="icon-btn" @click="searchConversations">
          <image class="icon" src="/static/search-icon.png" mode="aspectFit" />
        </view>
        <view class="icon-btn" @click="startNewConversation">
          <image class="icon" src="/static/add-icon.png" mode="aspectFit" />
        </view>
      </view>
    </view>

    <!-- 会话列表 -->
    <scroll-view 
      class="conversation-list" 
      scroll-y
      refresher-enabled
      @refresherrefresh="refreshConversations"
      :refresher-triggered="refreshing"
    >
      <view 
        v-for="conv in activeConversations" 
        :key="conv.id"
        class="conversation-item"
        @click="openChat(conv)"
      >
        <image 
          class="avatar" 
          :src="getUserAvatar(conv.otherUserId)" 
          mode="aspectFill"
          @click.stop="goToUserProfile(conv.otherUserId)"
        />
        <view class="conv-content">
          <view class="conv-top">
            <text class="name">{{ getUserName(conv.otherUserId) }}</text>
            <text class="time">{{ formatTime(conv.lastMessageTime) }}</text>
          </view>
          <view class="conv-bottom">
            <text class="preview">{{ getPreviewText(conv.lastMessageContent) }}</text>
            <view v-if="conv.unreadCount > 0" class="unread-badge">
              <text>{{ conv.unreadCount > 99 ? '99+' : conv.unreadCount }}</text>
            </view>
          </view>
        </view>
      </view>

      <view v-if="activeConversations.length === 0 && !loading" class="empty">
        <text>还没有消息</text>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'
import { messageApi, userApi } from '../../api/request'
import { checkLoginAndIntercept } from '../../utils/authGuard'
import { 
  getAllConversations, 
  getActiveConversations, 
  saveConversation, 
  generateConversationId,
  restoreConversation,
  clearUnreadCount
} from '../../utils/conversationStorage'
import { 
  batchGetUserInfoById, 
  batchSaveUserInfoById 
} from '../../utils/userStorage'
import { formatConversationTime } from '../../utils/timeFormatter'
import { connect as connectWS, disconnect as disconnectWS, on as wsOn, off as wsOff } from '../../utils/websocket'

const userStore = useUserStore()

// 状态
const conversations = ref([])
const loading = ref(false)
const refreshing = ref(false)
const unreadMenuCount = ref(0)
const unreadNotificationCount = ref(9) // 示例数据

// 计算活跃会话列表（未删除的，且属于当前用户）
const activeConversations = computed(() => {
  const currentUserId = userStore.user?.id
  if (!currentUserId) return []
  
  return conversations.value
    .filter(c => {
      // 只显示属于当前用户的会话
      return !c.deleted && (c.userId1 === currentUserId || c.userId2 === currentUserId)
    })
    .sort((a, b) => (b.lastMessageTime || 0) - (a.lastMessageTime || 0))
})

// 加载会话列表
const loadConversations = async () => {
  loading.value = true
  try {
    // 先从本地加载
    const localConversations = getAllConversations()
    conversations.value = localConversations

    // 从服务器获取最新会话列表
    const response = await messageApi.getPrivateConversations(50)
    const data = response.data?.data || response.data
    const serverConversations = Array.isArray(data) ? data : []

    // 合并服务器数据到本地
    serverConversations.forEach(serverConv => {
      const conversationId = generateConversationId(
        userStore.user?.id, 
        serverConv.otherUserId || serverConv.userId
      )
      
      const localConv = localConversations.find(c => c.id === conversationId)
      
      if (localConv) {
        // 更新本地会话信息
        saveConversation({
          id: conversationId,
          userId1: userStore.user?.id,
          userId2: serverConv.otherUserId || serverConv.userId,
          deleted: localConv.deleted || false,
          lastMessageTime: serverConv.lastMessageTime || localConv.lastMessageTime,
          lastMessageContent: serverConv.lastMessageContent || localConv.lastMessageContent,
          unreadCount: serverConv.unreadCount || localConv.unreadCount || 0
        })
      } else {
        // 创建新会话
        saveConversation({
          id: conversationId,
          userId1: userStore.user?.id,
          userId2: serverConv.otherUserId || serverConv.userId,
          deleted: false,
          lastMessageTime: serverConv.lastMessageTime,
          lastMessageContent: serverConv.lastMessageContent,
          unreadCount: serverConv.unreadCount || 0
        })
      }
    })

    // 重新加载本地会话，并过滤只属于当前用户的会话
    const allConversations = getAllConversations()
    const currentUserId = userStore.user?.id
    conversations.value = allConversations.filter(c => {
      return currentUserId && (c.userId1 === currentUserId || c.userId2 === currentUserId)
    })

    // 批量加载用户信息
    const userIds = [...new Set(
      conversations.value
        .map(c => c.userId1 === currentUserId ? c.userId2 : c.userId1)
        .filter(id => !!id && id !== currentUserId)
    )]
    
    await loadUserProfiles(userIds)
  } catch (error) {
    console.error('加载会话列表失败:', error)
    // 如果服务器请求失败，至少显示本地数据
    conversations.value = getAllConversations()
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

// 加载用户信息（优先使用本地缓存）
const loadUserProfiles = async (userIds) => {
  if (userIds.length === 0) return

  try {
    // 先从本地缓存获取
    const { users, missingIds } = batchGetUserInfoById(userIds)
    
    // 如果有缺失的用户信息，批量从服务器获取
    if (missingIds.length > 0) {
      const response = await userApi.batchGetUserProfiles(missingIds)
      const data = response.data?.data || response.data
      const serverUsers = Array.isArray(data) ? data : []
      
      // 保存到本地缓存
      batchSaveUserInfoById(serverUsers)
    }
  } catch (error) {
    console.warn('加载用户信息失败:', error)
  }
}

// 打开聊天页面
const openChat = (conv) => {
  const otherUserId = conv.userId1 === userStore.user?.id ? conv.userId2 : conv.userId1
  
  // 恢复会话（如果之前被删除）
  if (conv.deleted) {
    restoreConversation(conv.id)
    conversations.value = getAllConversations()
  }
  
  // 清除未读数
  clearUnreadCount(conv.id)
  
  // 跳转到聊天页面
  uni.navigateTo({
    url: `/pages/messages/chat?userId=${otherUserId}`
  })
}

// 刷新会话列表
const refreshConversations = () => {
  refreshing.value = true
  loadConversations()
}

// 获取用户信息
const getUserAvatar = (userId) => {
  const user = batchGetUserInfoById([userId]).users[0]
  return user?.avatar || '/static/default-avatar.png'
}

const getUserName = (userId) => {
  const user = batchGetUserInfoById([userId]).users[0]
  return user?.nickname || user?.username || `用户${userId}`
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  return formatConversationTime(time)
}

// 获取预览文本
const getPreviewText = (content) => {
  if (!content) return '现在开始聊天吧~'
  // 限制预览长度
  if (content.length > 30) {
    return content.substring(0, 30) + '...'
  }
  return content
}

// 显示菜单
const showMenu = () => {
  uni.showToast({
    title: '菜单功能',
    icon: 'none'
  })
}

// 显示通知
const showNotifications = () => {
  uni.showToast({
    title: '通知功能',
    icon: 'none'
  })
}

// 搜索会话
const searchConversations = () => {
  uni.showToast({
    title: '搜索功能',
    icon: 'none'
  })
}

// 开始新会话
const startNewConversation = () => {
  uni.showToast({
    title: '新会话功能',
    icon: 'none'
  })
}

// 跳转到用户主页
const goToUserProfile = (userId) => {
  if (!userId) return
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${userId}`
  })
}

// WebSocket 消息处理
const handleWebSocketMessage = (data) => {
  // 处理接收到的消息
  if (data.type === 'private_message') {
    const senderId = data.senderId
    const receiverId = data.receiverId
    
    // 判断是否是当前用户收到的消息
    if (receiverId === userStore.user?.id) {
      // 更新或创建会话
      const conversationId = generateConversationId(userStore.user?.id, senderId)
      const existingConv = conversations.value.find(c => c.id === conversationId)
      
      if (existingConv) {
        // 更新现有会话
        saveConversation({
          id: conversationId,
          userId1: userStore.user?.id,
          userId2: senderId,
          deleted: false,
          lastMessageTime: data.createTime || Date.now(),
          lastMessageContent: data.content,
          unreadCount: (existingConv.unreadCount || 0) + 1
        })
      } else {
        // 创建新会话
        saveConversation({
          id: conversationId,
          userId1: userStore.user?.id,
          userId2: senderId,
          deleted: false,
          lastMessageTime: data.createTime || Date.now(),
          lastMessageContent: data.content,
          unreadCount: 1
        })
      }
      
      // 重新加载会话列表
      loadConversations()
    }
  }
}

// 页面显示时刷新
onShow(async () => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('enterMessages', () => {
    // 登录成功后重新加载
    onShow()
  })
  if (!canProceed) return
  
  loadConversations()
  
  // 确保 WebSocket 已连接
  if (userStore.isLoggedIn && !wsOn) {
    connectWS()
    wsOn('message', handleWebSocketMessage)
  }
})

// 初始化
onMounted(() => {
  loadConversations()
  
  // 连接 WebSocket
  if (userStore.isLoggedIn) {
    connectWS()
    wsOn('message', handleWebSocketMessage)
  }
})

// 页面卸载时断开 WebSocket
onUnmounted(() => {
  wsOff('message', handleWebSocketMessage)
})
</script>

<style lang="scss" scoped>
.messages-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: #ffffff;
}

.top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20rpx 30rpx;
  padding-top: calc(20rpx + env(safe-area-inset-top));
  background-color: #ffffff;
  border-bottom: 1rpx solid #f0f0f0;
  position: sticky;
  top: 0;
  z-index: 100;
}

.top-left,
.top-right {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.title {
  font-size: 36rpx;
  font-weight: bold;
  color: #333333;
}

.icon-btn {
  position: relative;
  width: 60rpx;
  height: 60rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.icon {
  width: 48rpx;
  height: 48rpx;
}

.badge {
  position: absolute;
  top: 0;
  right: 0;
  min-width: 32rpx;
  height: 32rpx;
  background-color: #ff3b30;
  color: #ffffff;
  border-radius: 16rpx;
  font-size: 20rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 8rpx;
  border: 2rpx solid #ffffff;
}

.conversation-list {
  flex: 1;
  background-color: #ffffff;
}

.conversation-item {
  display: flex;
  align-items: center;
  padding: 24rpx 30rpx;
  border-bottom: 1rpx solid #f5f5f5;
  background-color: #ffffff;
  
  &:active {
    background-color: #f5f5f5;
  }
}

.avatar {
  width: 96rpx;
  height: 96rpx;
  border-radius: 50%;
  margin-right: 24rpx;
  background-color: #f0f0f0;
}

.conv-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.conv-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12rpx;
}

.name {
  font-size: 32rpx;
  font-weight: 500;
  color: #333333;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.time {
  font-size: 24rpx;
  color: #999999;
  margin-left: 20rpx;
  flex-shrink: 0;
}

.conv-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.preview {
  font-size: 28rpx;
  color: #666666;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.unread-badge {
  min-width: 36rpx;
  height: 36rpx;
  background-color: #ff3b30;
  color: #ffffff;
  border-radius: 18rpx;
  font-size: 22rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0 12rpx;
  margin-left: 16rpx;
  flex-shrink: 0;
}

.empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 400rpx;
  color: #999999;
  font-size: 28rpx;
}
</style>
