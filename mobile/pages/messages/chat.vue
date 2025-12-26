<template>
  <view class="chat-page">
    <!-- 顶部导航栏 -->
    <view class="chat-header">
      <view class="header-left" @click="goBack">
        <text class="back-text">‹</text>
      </view>
      <image 
        class="header-avatar" 
        :src="getUserAvatar(otherUserId)" 
        mode="aspectFill"
        @click="goToUserProfile"
      />
      <text class="header-name">{{ getUserName(otherUserId) }}</text>
      <view class="header-right">
        <view class="icon-btn" @click="startVideoCall">
          <image class="icon" src="/static/video-icon.png" mode="aspectFit" />
        </view>
        <view class="icon-btn" @click="showMenu">
          <image class="icon" src="/static/more-icon.png" mode="aspectFit" />
        </view>
      </view>
    </view>

    <!-- 消息列表 -->
    <scroll-view 
      class="chat-messages" 
      scroll-y 
      :scroll-top="scrollTop"
      scroll-with-animation
      @scrolltolower="loadMoreMessages"
    >
      <view 
        v-for="(msg, index) in messages" 
        :key="msg.id || index"
        class="message-wrapper"
      >
        <!-- 时间戳 -->
        <view 
          v-if="shouldShowTime(msg, index)"
          class="time-divider"
        >
          <text>{{ formatMessageTime(msg.createTime) }}</text>
        </view>

        <!-- 消息气泡 -->
        <view 
          class="message-item"
          :class="{ 'from-me': msg.senderId === currentUserId }"
        >
          <image 
            v-if="msg.senderId !== currentUserId"
            class="message-avatar" 
            :src="getUserAvatar(msg.senderId)" 
            mode="aspectFill"
          />
          <view class="message-bubble" :class="{ 'my-message': msg.senderId === currentUserId }">
            <!-- 文本消息 -->
            <text v-if="msg.messageType === 'text'" class="message-text">{{ msg.content }}</text>
            
            <!-- 图片消息 -->
            <image 
              v-else-if="msg.messageType === 'image'"
              class="message-image"
              :src="msg.content"
              mode="aspectFit"
              @click="previewImage(msg.content)"
            />
            
            <!-- 视频消息 -->
            <view v-else-if="msg.messageType === 'video'" class="message-video">
              <image 
                class="video-thumbnail"
                :src="msg.thumbnail || '/static/video-placeholder.png'"
                mode="aspectFill"
              />
              <image class="play-icon" src="/static/play-icon.png" mode="aspectFit" />
              <view v-if="msg.videoTitle" class="video-title">{{ msg.videoTitle }}</view>
              <view v-if="msg.videoAuthor" class="video-author">
                <image class="author-avatar" :src="msg.videoAuthorAvatar" mode="aspectFill" />
                <text>{{ msg.videoAuthor }}</text>
              </view>
            </view>
          </view>
          <image 
            v-if="msg.senderId === currentUserId"
            class="message-avatar" 
            :src="getCurrentUserAvatar()" 
            mode="aspectFill"
          />
        </view>

        <!-- 已读状态 -->
        <view 
          v-if="msg.senderId === currentUserId && msg.read"
          class="read-status"
        >
          <text>已读</text>
        </view>
      </view>

      <view v-if="messages.length === 0 && !loadingMessages" class="empty-chat">
        <text>现在开始聊天吧~</text>
      </view>
    </scroll-view>

    <!-- 快速反应按钮 -->
    <view class="quick-reactions">
      <view class="reaction-btn" @click="sendQuickReaction('打招呼')">
        <text class="emoji">👋</text>
        <text class="label">打招呼</text>
      </view>
      <view class="reaction-btn" @click="sendQuickReaction('比心')">
        <text class="emoji">🤞</text>
        <text class="label">比心</text>
      </view>
      <view class="reaction-btn" @click="sendQuickReaction('赞')">
        <text class="emoji">👍</text>
        <text class="label">赞</text>
      </view>
      <view class="reaction-btn" @click="sendQuickReaction('捂脸')">
        <text class="emoji">🤦</text>
        <text class="label">捂脸</text>
      </view>
      <view class="reaction-btn" @click="sendQuickReaction('玫瑰')">
        <text class="emoji">🌹</text>
        <text class="label">玫瑰</text>
      </view>
    </view>

    <!-- 输入区域 -->
    <view class="chat-input-area">
      <view class="input-left">
        <view class="icon-btn" @click="showMoreOptions">
          <image class="icon" src="/static/grid-icon.png" mode="aspectFit" />
        </view>
        <input 
          class="chat-input" 
          v-model="inputText"
          placeholder="发送消息"
          maxlength="500"
          @focus="onInputFocus"
          @blur="onInputBlur"
        />
      </view>
      <view class="input-right">
        <view class="send-btn" @click="handleSend" :disabled="!inputText.trim() || sending">
          <text class="send-text">发送</text>
        </view>
        <view class="icon-btn" @click="showVoiceInput">
          <image class="icon" src="/static/voice-icon.png" mode="aspectFit" />
        </view>
        <view class="icon-btn" @click="showEmoji">
          <image class="icon" src="/static/emoji-icon.png" mode="aspectFit" />
        </view>
        <view class="icon-btn" @click="showMore">
          <image class="icon" src="/static/plus-icon.png" mode="aspectFit" />
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'
import { messageApi, userApi } from '../../api/request'
import { 
  generateConversationId,
  restoreConversation,
  updateConversationLastMessage,
  clearUnreadCount,
  markConversationDeleted
} from '../../utils/conversationStorage'
import { 
  saveMessage, 
  getAllConversationMessages,
  markMessagesAsReadBefore
} from '../../utils/messageStorage'
import { connect as connectWS, disconnect as disconnectWS, on as wsOn, off as wsOff } from '../../utils/websocket'
import { 
  batchGetUserInfoById, 
  batchSaveUserInfoById 
} from '../../utils/userStorage'
import { formatMessageTime } from '../../utils/timeFormatter'

const userStore = useUserStore()

// 路由参数
const otherUserId = ref(null)
const currentUserId = ref(null)

// 状态
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const loadingMessages = ref(false)
const scrollTop = ref(0)

// 加载用户信息
const loadUserInfo = async () => {
  if (!otherUserId.value) return
  
  const { users, missingIds } = batchGetUserInfoById([otherUserId.value])
  
  if (missingIds.length > 0) {
    try {
      const response = await userApi.batchGetUserProfiles(missingIds)
      const data = response.data?.data || response.data
      const serverUsers = Array.isArray(data) ? data : []
      batchSaveUserInfoById(serverUsers)
    } catch (error) {
      console.warn('加载用户信息失败:', error)
    }
  }
}

// 加载消息
const loadMessages = async () => {
  if (!otherUserId.value || !currentUserId.value) return

  loadingMessages.value = true
  try {
    // 先从本地加载消息（传入当前用户ID）
    const localMessages = getAllConversationMessages(
      currentUserId.value,
      otherUserId.value,
      currentUserId.value,
      30
    )
    
    // 从服务器获取最新消息
    const response = await messageApi.getConversationMessages(otherUserId.value, 50)
    const data = response.data?.data || response.data
    const serverMessages = Array.isArray(data) ? data : []

    // 合并消息（去重）
    const messageMap = new Map()
    
    // 先添加本地消息
    localMessages.forEach(msg => {
      const key = `${msg.senderId}_${msg.createTime}`
      messageMap.set(key, {
        ...msg,
        id: key,
        messageType: 'text'
      })
    })
    
    // 再添加服务器消息（覆盖本地）
    serverMessages.forEach(msg => {
      const key = `${msg.senderId || msg.senderId}_${msg.createTime || msg.createTime}`
      messageMap.set(key, {
        senderId: msg.senderId || msg.senderId,
        content: msg.content || msg.content,
        createTime: msg.createTime || msg.createTime,
        read: msg.read !== undefined ? msg.read : false,
        messageType: msg.messageType || 'text',
        id: msg.id || key
      })
    })

    messages.value = Array.from(messageMap.values())
      .sort((a, b) => a.createTime - b.createTime)

    // 标记消息为已读
    if (messages.value.length > 0) {
      const lastMessage = messages.value[messages.value.length - 1]
      if (lastMessage.senderId === otherUserId.value) {
        markMessagesAsReadBefore(
          currentUserId.value,
          otherUserId.value,
          lastMessage.createTime,
          currentUserId.value
        )
      }
    }

    // 滚动到底部
    await nextTick()
    setTimeout(() => {
      scrollToBottom()
    }, 300)
  } catch (error) {
    console.error('加载消息失败:', error)
  } finally {
    loadingMessages.value = false
  }
}

// 发送消息
const handleSend = async () => {
  if (!inputText.value.trim() || !otherUserId.value || !currentUserId.value) return
  if (!userStore.isLoggedIn) {
    uni.showToast({
      title: '请先登录',
      icon: 'none'
    })
    return
  }

  const content = inputText.value.trim()
  sending.value = true

  try {
    // 先保存到本地（传入当前用户ID）
    const message = {
      senderId: currentUserId.value,
      content,
      createTime: Date.now(),
      read: false
    }
    
    saveMessage(currentUserId.value, otherUserId.value, message, currentUserId.value)
    
    // 发送到服务器
    const response = await messageApi.sendPrivateMessage({
      receiverId: otherUserId.value,
      content,
      messageType: 'text'
    })

    const serverMsg = response.data?.data || response.data
    if (serverMsg) {
      // 更新本地消息
      const index = messages.value.findIndex(m => 
        m.senderId === currentUserId.value && 
        Math.abs(m.createTime - message.createTime) < 1000
      )
      if (index >= 0) {
        messages.value[index] = {
          ...messages.value[index],
          id: serverMsg.id,
          ...serverMsg
        }
      } else {
        messages.value.push({
          ...message,
          id: serverMsg.id,
          ...serverMsg
        })
      }
    } else {
      // 如果服务器返回失败，至少显示本地消息
      messages.value.push({
        ...message,
        id: `local_${Date.now()}`,
        messageType: 'text'
      })
    }

    inputText.value = ''

    // 更新会话信息
    const conversationId = generateConversationId(currentUserId.value, otherUserId.value)
    updateConversationLastMessage(conversationId, content, message.createTime)
    restoreConversation(conversationId)

    // 滚动到底部
    await nextTick()
    scrollToBottom()
  } catch (error) {
    console.error('发送失败:', error)
    uni.showToast({
      title: error.message || '发送失败',
      icon: 'none'
    })
  } finally {
    sending.value = false
  }
}

// 发送快速反应
const sendQuickReaction = (reaction) => {
  const reactionMap = {
    '打招呼': '👋',
    '比心': '🤞',
    '赞': '👍',
    '捂脸': '🤦',
    '玫瑰': '🌹'
  }
  
  inputText.value = reactionMap[reaction] || reaction
  handleSend()
}

// 加载更多消息
const loadMoreMessages = () => {
  // 可以在这里实现加载历史消息
}

// 滚动到底部
const scrollToBottom = () => {
  setTimeout(() => {
    scrollTop.value = 99999
  }, 100)
}

// 判断是否显示时间戳
const shouldShowTime = (msg, index) => {
  if (index === 0) return true
  
  const prevMsg = messages.value[index - 1]
  const timeDiff = msg.createTime - prevMsg.createTime
  
  // 如果两条消息间隔超过5分钟，显示时间戳
  return timeDiff > 5 * 60 * 1000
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

const getCurrentUserAvatar = () => {
  return userStore.user?.avatar || '/static/default-avatar.png'
}

// 预览图片
const previewImage = (url) => {
  uni.previewImage({
    urls: [url],
    current: url
  })
}

// 返回
const goBack = () => {
  uni.navigateBack()
}

// 跳转到用户主页
const goToUserProfile = () => {
  if (!otherUserId.value) return
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${otherUserId.value}`
  })
}

// 视频通话
const startVideoCall = () => {
  uni.showToast({
    title: '视频通话功能',
    icon: 'none'
  })
}

// 显示菜单
const showMenu = () => {
  uni.showToast({
    title: '更多功能',
    icon: 'none'
  })
}

// 输入框聚焦
const onInputFocus = () => {
  setTimeout(() => {
    scrollToBottom()
  }, 300)
}

// 输入框失焦
const onInputBlur = () => {
  // 可以在这里处理输入框失焦逻辑
}

// 显示更多选项
const showMoreOptions = () => {
  uni.showToast({
    title: '更多选项',
    icon: 'none'
  })
}

// 语音输入
const showVoiceInput = () => {
  uni.showToast({
    title: '语音输入功能',
    icon: 'none'
  })
}

// 显示表情
const showEmoji = () => {
  uni.showToast({
    title: '表情功能',
    icon: 'none'
  })
}

// 显示更多
const showMore = () => {
  uni.showToast({
    title: '更多功能',
    icon: 'none'
  })
}

// 路由参数
onLoad((options) => {
  if (options.userId) {
    otherUserId.value = Number(options.userId)
    currentUserId.value = userStore.user?.id
    
    // 恢复会话
    if (currentUserId.value && otherUserId.value) {
      const conversationId = generateConversationId(currentUserId.value, otherUserId.value)
      restoreConversation(conversationId)
      clearUnreadCount(conversationId)
    }
    
    loadUserInfo()
    loadMessages()
  }
})

// 页面显示时刷新
onShow(() => {
  if (otherUserId.value && currentUserId.value) {
    loadMessages()
  }
})

// WebSocket 消息处理
const handleWebSocketMessage = (data) => {
  // 处理接收到的消息
  if (data.type === 'private_message' && data.senderId === otherUserId.value) {
    // 收到来自当前聊天对象的消息
    const message = {
      id: data.messageId || `ws_${Date.now()}`,
      senderId: data.senderId,
      content: data.content,
      createTime: data.createTime || Date.now(),
      read: false,
      messageType: data.messageType || 'text'
    }
    
    // 保存到本地
    saveMessage(currentUserId.value, otherUserId.value, message, currentUserId.value)
    
    // 添加到消息列表
    messages.value.push(message)
    
    // 更新会话信息
    const conversationId = generateConversationId(currentUserId.value, otherUserId.value)
    updateConversationLastMessage(conversationId, message.content, message.createTime)
    
    // 滚动到底部
    nextTick(() => {
      scrollToBottom()
    })
  }
}

// 初始化
onMounted(() => {
  currentUserId.value = userStore.user?.id
  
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
.chat-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  background-color: #f5f5f5;
}

.chat-header {
  display: flex;
  align-items: center;
  padding: 20rpx 30rpx;
  padding-top: calc(20rpx + env(safe-area-inset-top));
  background-color: #ffffff;
  border-bottom: 1rpx solid #f0f0f0;
  position: sticky;
  top: 0;
  z-index: 100;
  min-height: calc(88rpx + env(safe-area-inset-top));
}

.header-left {
  margin-right: 20rpx;
}

.back-text {
  font-size: 48rpx;
  color: #333333;
  line-height: 1;
  font-weight: 300;
}

.header-avatar {
  width: 72rpx;
  height: 72rpx;
  border-radius: 50%;
  margin-right: 20rpx;
  background-color: #f0f0f0;
}

.header-name {
  flex: 1;
  font-size: 32rpx;
  font-weight: 500;
  color: #333333;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20rpx;
}

.icon-btn {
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

.chat-messages {
  flex: 1;
  padding: 20rpx 30rpx;
  background-color: #f5f5f5;
}

.message-wrapper {
  margin-bottom: 20rpx;
}

.time-divider {
  text-align: center;
  margin: 30rpx 0;
  
  text {
    font-size: 22rpx;
    color: #999999;
    background-color: rgba(0, 0, 0, 0.05);
    padding: 8rpx 16rpx;
    border-radius: 8rpx;
  }
}

.message-item {
  display: flex;
  align-items: flex-start;
  margin-bottom: 12rpx;
  
  &.from-me {
    justify-content: flex-end;
    
    .message-bubble {
      background-color: #2563eb;
      color: #ffffff;
    }
  }
}

.message-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  margin: 0 16rpx;
  background-color: #f0f0f0;
  flex-shrink: 0;
}

.message-bubble {
  max-width: 60%;
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 20rpx;
  word-wrap: break-word;
  
  &.my-message {
    background-color: #2563eb;
    color: #ffffff;
  }
}

.message-text {
  font-size: 28rpx;
  line-height: 1.6;
  color: inherit;
}

.message-image {
  max-width: 400rpx;
  max-height: 600rpx;
  border-radius: 8rpx;
}

.message-video {
  position: relative;
  width: 400rpx;
  border-radius: 8rpx;
  overflow: hidden;
}

.video-thumbnail {
  width: 100%;
  height: 300rpx;
  background-color: #000000;
}

.play-icon {
  position: absolute;
  top: 50%;
  left: 50%;
  transform: translate(-50%, -50%);
  width: 80rpx;
  height: 80rpx;
}

.video-title {
  padding: 16rpx;
  font-size: 24rpx;
  color: #ffffff;
  background: linear-gradient(to top, rgba(0,0,0,0.6), transparent);
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
}

.video-author {
  display: flex;
  align-items: center;
  padding: 12rpx 16rpx;
  background-color: rgba(0, 0, 0, 0.3);
  
  .author-avatar {
    width: 32rpx;
    height: 32rpx;
    border-radius: 50%;
    margin-right: 8rpx;
  }
  
  text {
    font-size: 22rpx;
    color: #ffffff;
  }
}

.read-status {
  text-align: right;
  padding-right: 20rpx;
  margin-top: -8rpx;
  margin-bottom: 12rpx;
  
  text {
    font-size: 20rpx;
    color: #999999;
  }
}

.empty-chat {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 400rpx;
  color: #999999;
  font-size: 28rpx;
}

.quick-reactions {
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 20rpx 30rpx;
  background-color: #ffffff;
  border-top: 1rpx solid #f0f0f0;
}

.reaction-btn {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  
  .emoji {
    font-size: 48rpx;
  }
  
  .label {
    font-size: 20rpx;
    color: #666666;
  }
}

.chat-input-area {
  display: flex;
  align-items: center;
  padding: 20rpx 30rpx;
  padding-bottom: calc(20rpx + env(safe-area-inset-bottom));
  background-color: #ffffff;
  border-top: 1rpx solid #f0f0f0;
}

.input-left {
  flex: 1;
  display: flex;
  align-items: center;
  background-color: #f5f5f5;
  border-radius: 40rpx;
  padding: 0 20rpx;
  margin-right: 20rpx;
}

.chat-input {
  flex: 1;
  height: 72rpx;
  font-size: 28rpx;
  color: #333333;
}

.input-right {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.send-btn {
  padding: 16rpx 32rpx;
  background-color: #2563eb;
  border-radius: 40rpx;
  
  &:disabled {
    background-color: #cccccc;
  }
}

.send-text {
  font-size: 28rpx;
  color: #ffffff;
}
</style>
