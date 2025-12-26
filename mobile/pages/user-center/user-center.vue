<template>
  <view class="user-center-container">
    <!-- 用户信息头部 -->
    <view class="user-header">
      <image 
        class="header-avatar" 
        :src="user?.avatar || '/static/default-avatar.png'" 
        mode="aspectFill"
      />
      <text class="header-nickname">{{ user?.nickname || '用户' }}</text>
      <text class="header-username">@{{ user?.username || '' }}</text>
      <text class="header-bio">{{ user?.bio || '这位用户还没有简介~' }}</text>

      <view class="stats">
        <view class="stat-item">
          <text class="stat-value">{{ user?.followerCount || 0 }}</text>
          <text class="stat-label">粉丝</text>
        </view>
        <view class="stat-item">
          <text class="stat-value">{{ user?.followingCount || 0 }}</text>
          <text class="stat-label">关注</text>
        </view>
        <view class="stat-item">
          <text class="stat-value">{{ user?.contentCount || 0 }}</text>
          <text class="stat-label">内容</text>
        </view>
      </view>

      <view class="actions" v-if="!isSelf">
        <button 
          class="action-btn" 
          :class="{ following: isFollowing }"
          @click="handleFollow"
        >
          {{ isFollowing ? '已关注' : '关注' }}
        </button>
        <button class="action-btn secondary" @click="goToMessages">
          私信
        </button>
      </view>
    </view>

    <!-- 内容列表 -->
    <scroll-view 
      class="content-list" 
      scroll-y
      @scrolltolower="loadMore"
      refresher-enabled
      @refresherrefresh="refresh"
      :refresher-triggered="refreshing"
    >
      <view 
        v-for="item in contentList" 
        :key="item.id" 
        class="content-card"
      >
        <!-- 内容展示，参考首页实现 -->
        <view class="content-text">{{ item.text }}</view>
        <view class="content-time">{{ formatTime(item.createTime) }}</view>
      </view>

      <view v-if="contentList.length === 0 && !loading" class="empty">
        <text>还没有发布内容</text>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useUserStore } from '../../stores/user'
import { userApi, contentApi } from '../../api/request'
import { onLoad } from '@dcloudio/uni-app'

const userStore = useUserStore()

const userId = ref(null)
const user = ref(null)
const contentList = ref([])
const loading = ref(false)
const refreshing = ref(false)
const page = ref(1)

const isSelf = computed(() => {
  return userStore.user?.id === userId.value
})

const isFollowing = computed(() => {
  return user.value?.isFollowing || false
})

const loadUserProfile = async () => {
  if (!userId.value) return

  try {
    const response = await userApi.getUserProfile(userId.value)
    user.value = response.data?.data || response.data
  } catch (error) {
    console.error('加载用户信息失败:', error)
    uni.showToast({
      title: '加载失败',
      icon: 'none'
    })
  }
}

const loadContents = async (reset = false) => {
  if (!userId.value || loading.value) return

  loading.value = true

  try {
    if (reset) {
      page.value = 1
    }

    const response = await contentApi.getUserContents(userId.value, page.value, 10)
    const data = response.data?.data || response.data
    const list = data?.records || data?.list || []

    if (reset) {
      contentList.value = list
    } else {
      contentList.value = [...contentList.value, ...list]
    }

    if (list.length >= 10) {
      page.value++
    }
  } catch (error) {
    console.error('加载内容失败:', error)
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

const handleFollow = async () => {
  if (!userStore.isLoggedIn) {
    uni.showToast({
      title: '请先登录',
      icon: 'none'
    })
    return
  }

  try {
    if (isFollowing.value) {
      await userApi.unfollowUser(userId.value)
      user.value.isFollowing = false
    } else {
      await userApi.followUser(userId.value)
      user.value.isFollowing = true
    }

    uni.showToast({
      title: isFollowing.value ? '已取消关注' : '关注成功',
      icon: 'success'
    })
  } catch (error) {
    console.error('关注操作失败:', error)
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

const goToMessages = () => {
  uni.navigateTo({
    url: `/pages/messages/messages?userId=${userId.value}`
  })
}

const refresh = () => {
  refreshing.value = true
  loadUserProfile()
  loadContents(true)
}

const loadMore = () => {
  loadContents()
}

const formatTime = (time) => {
  if (!time) return ''
  const date = new Date(time)
  return date.toLocaleDateString('zh-CN')
}

onLoad((options) => {
  if (options.userId) {
    userId.value = Number(options.userId)
    loadUserProfile()
    loadContents(true)
  }
})
</script>

<style lang="scss" scoped>
.user-center-container {
  min-height: 100vh;
  background-color: #F8F8F8;
}

.user-header {
  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%);
  padding: 60rpx 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.header-avatar {
  width: 160rpx;
  height: 160rpx;
  border-radius: 50%;
  margin-bottom: 20rpx;
  border: 4rpx solid #ffffff;
}

.header-nickname {
  font-size: 36rpx;
  font-weight: bold;
  color: #ffffff;
  margin-bottom: 10rpx;
}

.header-username {
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.8);
  margin-bottom: 20rpx;
}

.header-bio {
  font-size: 26rpx;
  color: rgba(255, 255, 255, 0.9);
  text-align: center;
  margin-bottom: 30rpx;
}

.stats {
  display: flex;
  gap: 60rpx;
  margin-bottom: 30rpx;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.stat-value {
  font-size: 32rpx;
  font-weight: bold;
  color: #ffffff;
  margin-bottom: 8rpx;
}

.stat-label {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.8);
}

.actions {
  display: flex;
  gap: 20rpx;
}

.action-btn {
  padding: 20rpx 40rpx;
  background-color: #ffffff;
  color: #2563EB;
  border: none;
  border-radius: 40rpx;
  font-size: 28rpx;
  font-weight: bold;
  
  &.following {
    background-color: transparent;
    color: #ffffff;
    border: 1rpx solid #ffffff;
  }
  
  &.secondary {
    background-color: rgba(255, 255, 255, 0.2);
    color: #ffffff;
  }
}

.content-list {
  margin-top: 20rpx;
}

.content-card {
  background-color: #ffffff;
  margin: 20rpx;
  padding: 30rpx;
  border-radius: 16rpx;
}

.content-text {
  font-size: 30rpx;
  line-height: 1.6;
  color: #333;
  margin-bottom: 20rpx;
}

.content-time {
  font-size: 24rpx;
  color: #999;
}

.empty {
  text-align: center;
  padding: 100rpx 0;
  color: #999;
  font-size: 28rpx;
}
</style>


