<template>
  <view class="user-center-page">
    <!-- 顶部导航栏 -->
    <view class="top-bar">
      <view class="back-btn" @click="goBack">
        <image class="back-icon" src="/static/back-icon.png" mode="aspectFit" />
      </view>
      <text class="title">{{ user?.nickname || '用户主页' }}</text>
      <view class="more-btn" @click="showMore">
        <image class="more-icon" src="/static/more-icon.png" mode="aspectFit" />
      </view>
    </view>

    <!-- 用户信息区域 -->
    <view class="user-header">
      <view class="header-top">
        <image 
          class="avatar" 
          :src="user?.avatar || '/static/default-avatar.png'" 
          mode="aspectFill"
        />
        <view class="user-info">
          <view class="name-row">
            <text class="nickname">{{ user?.nickname || '用户' }}</text>
            <view class="remark-btn" @click="setRemark">
              <text class="remark-text">设置备注</text>
            </view>
          </view>
          <view class="username-row">
            <text class="username">抖音号: {{ user?.username || user?.id || '' }}</text>
            <image class="copy-icon" src="/static/copy-icon.png" mode="aspectFit" @click="copyUsername" />
          </view>
        </view>
      </view>

      <!-- 统计数据 -->
      <view class="stats-row">
        <view class="stat-item" @click="showLikes">
          <text class="stat-value">{{ user?.likeCount || 0 }}</text>
          <text class="stat-label">获赞</text>
        </view>
        <view class="stat-item" @click="showFollowing">
          <text class="stat-value">{{ user?.followingCount || 0 }}</text>
          <text class="stat-label">关注</text>
        </view>
        <view class="stat-item" @click="showFollowers">
          <text class="stat-value">{{ user?.followerCount || 0 }}</text>
          <text class="stat-label">粉丝</text>
        </view>
      </view>

      <!-- 关系信息 -->
      <view class="relation-info" v-if="!isSelf && user">
        <view class="relation-item" v-if="user.isFollowing && user.isFollowed">
          <text class="relation-icon">👥</text>
          <text class="relation-text">互相关注</text>
        </view>
        <view class="relation-item" v-else-if="user.isFollowed">
          <text class="relation-icon">👤</text>
          <text class="relation-text">他关注了你</text>
        </view>
      </view>

      <!-- 操作按钮 -->
      <view class="action-buttons" v-if="!isSelf">
        <view 
          class="action-btn" 
          :class="{ 'following': isFollowing }"
          @click="handleFollow"
        >
          <text class="btn-text">{{ getFollowButtonText() }}</text>
          <image v-if="isFollowing" class="arrow-icon" src="/static/arrow-down-icon.png" mode="aspectFit" />
        </view>
        <view class="action-btn secondary" @click="sendMessage">
          <image class="message-icon" src="/static/message-icon.png" mode="aspectFit" />
          <text class="btn-text">发私信</text>
        </view>
      </view>
    </view>

    <!-- Tab 切换 -->
    <view class="tabs">
      <view 
        class="tab-item" 
        :class="{ active: activeTab === 'works' }"
        @click="switchTab('works')"
      >
        <text class="tab-text">作品</text>
        <text class="tab-count" v-if="worksCount > 0">{{ worksCount }}</text>
        <image v-if="activeTab === 'works'" class="arrow-icon" src="/static/arrow-down-icon.png" mode="aspectFit" />
      </view>
      <view 
        class="tab-item" 
        :class="{ active: activeTab === 'favorites' }"
        @click="switchTab('favorites')"
      >
        <text class="tab-text">收藏</text>
      </view>
      <view 
        class="tab-item" 
        :class="{ active: activeTab === 'likes' }"
        @click="switchTab('likes')"
      >
        <text class="tab-text">喜欢</text>
      </view>
    </view>

    <!-- 内容展示 -->
    <scroll-view 
      class="content-container" 
      scroll-y
      @scrolltolower="loadMore"
      refresher-enabled
      @refresherrefresh="refresh"
      :refresher-triggered="refreshing"
    >
      <!-- 作品：网格展示 -->
      <view v-if="activeTab === 'works'" class="grid-container">
        <view 
          v-for="item in contentList" 
          :key="item.id" 
          class="grid-item"
          @click="goToDetail(item.id)"
        >
          <image 
            v-if="item.images && item.images.length > 0"
            class="grid-image" 
            :src="item.images[0]" 
            mode="aspectFill"
          />
          <view v-else class="grid-placeholder">
            <text class="placeholder-text">{{ item.text?.substring(0, 20) || '无图片' }}</text>
          </view>
          <view class="grid-overlay">
            <view class="overlay-stats">
              <image class="play-icon" src="/static/play-icon.png" mode="aspectFit" />
              <text class="view-count">{{ item.viewCount || 0 }}</text>
            </view>
          </view>
        </view>
      </view>

      <!-- 收藏和喜欢：内容流展示 -->
      <view v-else class="content-list">
        <view 
          v-for="item in contentList" 
          :key="item.id" 
          class="content-item"
          @click="goToDetail(item.id)"
        >
          <view class="content-header">
            <image 
              class="content-user-avatar" 
              :src="getUserAvatar(item.userId)" 
              mode="aspectFill"
              @click.stop="goToUserProfile(item.userId)"
            />
            <view class="content-user-info">
              <text class="content-user-name">{{ getUserName(item.userId) }}</text>
              <text class="content-time">{{ formatTime(item.createTime) }}</text>
            </view>
          </view>
          <view class="content-text">{{ item.text }}</view>
          <view v-if="item.images && item.images.length > 0" class="content-images">
            <image 
              v-for="(img, idx) in item.images.slice(0, 3)" 
              :key="idx"
              class="content-image" 
              :src="img" 
              mode="aspectFill"
            />
          </view>
        </view>
      </view>

      <view v-if="contentList.length === 0 && !loading" class="empty">
        <text class="empty-text">{{ getEmptyText() }}</text>
      </view>

      <view v-if="loading" class="loading">
        <text>加载中...</text>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../../stores/user'
import { userApi, contentApi, favoriteApi, likeApi } from '../../api/request'
import { onLoad } from '@dcloudio/uni-app'
import { batchGetUserInfoById, batchSaveUserInfoById } from '../../utils/userStorage'
import { checkLoginAndIntercept } from '../../utils/authGuard'

const userStore = useUserStore()

// 状态
const userId = ref(null)
const user = ref(null)
const activeTab = ref('works') // works, favorites, likes
const contentList = ref([])
const loading = ref(false)
const refreshing = ref(false)
const page = ref(1)
const pageSize = ref(20)

// 计算属性
const isSelf = computed(() => {
  return userStore.user?.id === userId.value
})

const isFollowing = computed(() => {
  return user.value?.isFollowing || false
})

const worksCount = computed(() => {
  return user.value?.contentCount || 0
})

// 加载用户信息
const loadUserProfile = async () => {
  if (!userId.value) return

  try {
    const response = await userApi.getUserProfile(userId.value)
    const data = response.data?.data || response.data
    user.value = data
    
    // 保存到本地缓存
    if (data && data.id) {
      const { batchSaveUserInfoById } = await import('../../utils/userStorage')
      batchSaveUserInfoById([data])
    }
  } catch (error) {
    console.error('加载用户信息失败:', error)
    uni.showToast({
      title: '加载失败',
      icon: 'none'
    })
  }
}

// 加载内容列表
const loadContents = async (reset = false) => {
  if (!userId.value || loading.value) return

  loading.value = true

  try {
    if (reset) {
      page.value = 1
      contentList.value = []
    }

    let response
    switch (activeTab.value) {
      case 'works':
        // 加载用户发布的内容
        response = await contentApi.getUserContents(userId.value, page.value, pageSize.value)
        break
      case 'favorites':
        // 加载用户收藏的内容
        response = await favoriteApi.getUserFavoriteContents(userId.value, page.value, pageSize.value)
        break
      case 'likes':
        // 加载用户喜欢的内容
        response = await likeApi.getUserLikeContents(userId.value, page.value, pageSize.value)
        break
    }

    const data = response.data?.data || response.data
    let list = []
    
    if (Array.isArray(data)) {
      list = data
    } else if (data && typeof data === 'object') {
      list = data.records || data.list || data.data || []
    }

    if (reset) {
      contentList.value = list
    } else {
      contentList.value = [...contentList.value, ...list]
    }

    // 批量加载用户信息
    const userIds = [...new Set(list.map(item => item.userId).filter(id => id))]
    if (userIds.length > 0) {
      const { batchGetUserInfoById, batchSaveUserInfoById } = await import('../../utils/userStorage')
      const { users, missingIds } = batchGetUserInfoById(userIds)
      
      if (missingIds.length > 0) {
        try {
          const userResponse = await userApi.batchGetUserProfiles(missingIds)
          const userData = userResponse.data?.data || userResponse.data
          const serverUsers = Array.isArray(userData) ? userData : []
          batchSaveUserInfoById(serverUsers)
        } catch (error) {
          console.warn('批量加载用户信息失败:', error)
        }
      }
    }

    if (list.length >= pageSize.value) {
      page.value++
    }
  } catch (error) {
    console.error('加载内容失败:', error)
    uni.showToast({
      title: '加载失败',
      icon: 'none'
    })
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

// 切换Tab
const switchTab = (tab) => {
  if (activeTab.value === tab) return
  activeTab.value = tab
  page.value = 1
  loadContents(true)
}

// 关注/取消关注
const handleFollow = async () => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('follow', () => {
    handleFollow()
  })
  if (!canProceed) return

  try {
    if (isFollowing.value) {
      await userApi.unfollowUser(userId.value)
      user.value.isFollowing = false
      user.value.followerCount = Math.max(0, (user.value.followerCount || 0) - 1)
    } else {
      await userApi.followUser(userId.value)
      user.value.isFollowing = true
      user.value.followerCount = (user.value.followerCount || 0) + 1
    }

    uni.showToast({
      title: isFollowing.value ? '已取消关注' : '关注成功',
      icon: 'success'
    })
  } catch (error) {
    console.error('关注操作失败:', error)
    uni.showToast({
      title: error.message || '操作失败',
      icon: 'none'
    })
  }
}

// 获取关注按钮文本
const getFollowButtonText = () => {
  if (isFollowing.value) {
    if (user.value?.isFollowed) {
      return '互相关注'
    }
    return '已关注'
  }
  return '关注'
}

// 发送私信
const sendMessage = () => {
  uni.navigateTo({
    url: `/pages/messages/chat?userId=${userId.value}`
  })
}

// 返回
const goBack = () => {
  uni.navigateBack()
}

// 显示更多
const showMore = () => {
  uni.showActionSheet({
    itemList: ['举报', '拉黑'],
    success: (res) => {
      if (res.tapIndex === 0) {
        uni.showToast({
          title: '举报功能开发中',
          icon: 'none'
        })
      } else if (res.tapIndex === 1) {
        uni.showToast({
          title: '拉黑功能开发中',
          icon: 'none'
        })
      }
    }
  })
}

// 设置备注
const setRemark = () => {
  uni.showToast({
    title: '设置备注功能开发中',
    icon: 'none'
  })
}

// 复制用户名
const copyUsername = () => {
  const username = user.value?.username || user.value?.id || ''
  uni.setClipboardData({
    data: String(username),
    success: () => {
      uni.showToast({
        title: '已复制',
        icon: 'success'
      })
    }
  })
}

// 显示获赞列表
const showLikes = () => {
  uni.showToast({
    title: '获赞列表功能开发中',
    icon: 'none'
  })
}

// 显示关注列表
const showFollowing = () => {
  uni.showToast({
    title: '关注列表功能开发中',
    icon: 'none'
  })
}

// 显示粉丝列表
const showFollowers = () => {
  uni.showToast({
    title: '粉丝列表功能开发中',
    icon: 'none'
  })
}

// 跳转到详情
const goToDetail = (contentId) => {
  uni.navigateTo({
    url: `/pages/detail/detail?id=${contentId}`
  })
}

// 刷新
const refresh = () => {
  refreshing.value = true
  loadUserProfile()
  loadContents(true)
}

// 加载更多
const loadMore = () => {
  if (!loading.value) {
    loadContents()
  }
}

// 获取空状态文本
const getEmptyText = () => {
  switch (activeTab.value) {
    case 'works':
      return '还没有发布作品'
    case 'favorites':
      return '还没有收藏内容'
    case 'likes':
      return '还没有喜欢的内容'
    default:
      return '暂无内容'
  }
}

// 获取用户信息
const getUserAvatar = (userId) => {
  if (!userId) return '/static/default-avatar.png'
  const user = batchGetUserInfoById([userId]).users[0]
  return user?.avatar || '/static/default-avatar.png'
}

const getUserName = (userId) => {
  if (!userId) return '用户'
  const user = batchGetUserInfoById([userId]).users[0]
  return user?.nickname || user?.username || `用户${userId}`
}

// 格式化时间
const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)
  
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  
  const month = (date.getMonth() + 1).toString().padStart(2, '0')
  const day = date.getDate().toString().padStart(2, '0')
  return `${month}-${day}`
}

// 跳转到用户主页
const goToUserProfile = (userId) => {
  if (!userId) return
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${userId}`
  })
}

// 初始化
onLoad((options) => {
  if (options.userId) {
    userId.value = Number(options.userId)
    loadUserProfile()
    loadContents(true)
  }
})
</script>

<style lang="scss" scoped>
.user-center-page {
  min-height: 100vh;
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

.back-btn,
.more-btn {
  width: 60rpx;
  height: 60rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.back-icon,
.more-icon {
  width: 48rpx;
  height: 48rpx;
}

.title {
  font-size: 36rpx;
  font-weight: bold;
  color: #333333;
}

.user-header {
  padding: 40rpx 30rpx;
  background-color: #ffffff;
}

.header-top {
  display: flex;
  align-items: flex-start;
  margin-bottom: 30rpx;
}

.avatar {
  width: 160rpx;
  height: 160rpx;
  border-radius: 50%;
  margin-right: 30rpx;
  background-color: #f0f0f0;
}

.user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.name-row {
  display: flex;
  align-items: center;
  margin-bottom: 12rpx;
}

.nickname {
  font-size: 40rpx;
  font-weight: bold;
  color: #333333;
  margin-right: 20rpx;
}

.remark-btn {
  padding: 8rpx 20rpx;
  background-color: #f5f5f5;
  border-radius: 20rpx;
}

.remark-text {
  font-size: 24rpx;
  color: #666666;
}

.username-row {
  display: flex;
  align-items: center;
}

.username {
  font-size: 28rpx;
  color: #666666;
  margin-right: 12rpx;
}

.copy-icon {
  width: 32rpx;
  height: 32rpx;
}

.stats-row {
  display: flex;
  justify-content: space-around;
  padding: 30rpx 0;
  border-top: 1rpx solid #f0f0f0;
  border-bottom: 1rpx solid #f0f0f0;
  margin-bottom: 20rpx;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-value {
  font-size: 36rpx;
  font-weight: bold;
  color: #333333;
  margin-bottom: 8rpx;
}

.stat-label {
  font-size: 24rpx;
  color: #666666;
}

.relation-info {
  margin-bottom: 20rpx;
}

.relation-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.relation-icon {
  font-size: 28rpx;
}

.relation-text {
  font-size: 26rpx;
  color: #666666;
}

.action-buttons {
  display: flex;
  gap: 20rpx;
  margin-top: 20rpx;
}

.action-btn {
  flex: 1;
  height: 80rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 40rpx;
  background-color: #ff2442;
  
  &.following {
    background-color: #f5f5f5;
  }
  
  &.secondary {
    background-color: #ffffff;
    border: 1rpx solid #e0e0e0;
  }
}

.btn-text {
  font-size: 32rpx;
  font-weight: 500;
  color: #ffffff;
}

.following .btn-text {
  color: #333333;
}

.secondary .btn-text {
  color: #333333;
}

.arrow-icon {
  width: 24rpx;
  height: 24rpx;
  margin-left: 8rpx;
}

.message-icon {
  width: 36rpx;
  height: 36rpx;
  margin-right: 8rpx;
}

.tabs {
  display: flex;
  border-bottom: 1rpx solid #f0f0f0;
  background-color: #ffffff;
}

.tab-item {
  flex: 1;
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  position: relative;
  
  &.active {
    .tab-text {
      color: #333333;
      font-weight: bold;
    }
    
    &::after {
      content: '';
      position: absolute;
      bottom: 0;
      left: 50%;
      transform: translateX(-50%);
      width: 60rpx;
      height: 4rpx;
      background-color: #333333;
      border-radius: 2rpx;
    }
  }
}

.tab-text {
  font-size: 32rpx;
  color: #999999;
}

.tab-count {
  font-size: 24rpx;
  color: #999999;
  margin-left: 8rpx;
}

.content-container {
  flex: 1;
  background-color: #ffffff;
}

.grid-container {
  display: flex;
  flex-wrap: wrap;
  padding: 4rpx;
}

.grid-item {
  width: calc(33.333% - 8rpx);
  aspect-ratio: 1;
  margin: 4rpx;
  position: relative;
  border-radius: 4rpx;
  overflow: hidden;
  background-color: #f5f5f5;
}

.grid-image {
  width: 100%;
  height: 100%;
}

.grid-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f0f0f0;
}

.placeholder-text {
  font-size: 24rpx;
  color: #999999;
  padding: 20rpx;
  text-align: center;
}

.grid-overlay {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background: linear-gradient(to top, rgba(0,0,0,0.6), transparent);
  padding: 12rpx;
}

.overlay-stats {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.play-icon {
  width: 24rpx;
  height: 24rpx;
}

.view-count {
  font-size: 22rpx;
  color: #ffffff;
}

.empty {
  padding: 100rpx 0;
  text-align: center;
}

.empty-text {
  font-size: 28rpx;
  color: #999999;
}

.loading {
  padding: 40rpx 0;
  text-align: center;
  font-size: 28rpx;
  color: #999999;
}

.content-list {
  padding: 20rpx;
}

.content-item {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 30rpx;
  margin-bottom: 20rpx;
  border: 1rpx solid #f0f0f0;
}

.content-header {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;
}

.content-user-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 50%;
  margin-right: 20rpx;
  background-color: #f0f0f0;
}

.content-user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.content-user-name {
  font-size: 28rpx;
  font-weight: 500;
  color: #333333;
  margin-bottom: 8rpx;
}

.content-time {
  font-size: 24rpx;
  color: #999999;
}

.content-text {
  font-size: 30rpx;
  line-height: 1.6;
  color: #333333;
  margin-bottom: 20rpx;
  word-break: break-word;
}

.content-images {
  display: flex;
  gap: 10rpx;
  flex-wrap: wrap;
}

.content-image {
  width: calc(33.333% - 7rpx);
  aspect-ratio: 1;
  border-radius: 8rpx;
  background-color: #f0f0f0;
}
</style>
