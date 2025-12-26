<template>
  <view class="detail-container">
    <scroll-view class="detail-scroll" scroll-y>
      <view class="content-card">
        <!-- 用户信息 -->
        <view class="user-info">
          <image 
            class="avatar" 
            :src="getUserAvatar(content?.userId)" 
            mode="aspectFill"
            @click="goToUserProfile(content?.userId)"
          />
          <view class="user-details">
            <text class="nickname">{{ getUserName(content?.userId) }}</text>
            <text class="username">@{{ getUserUsername(content?.userId) }}</text>
          </view>
        </view>

        <!-- 内容 -->
        <view class="content-text">
          <text>{{ content?.text }}</text>
        </view>

        <!-- 图片 -->
        <view v-if="content?.images && content.images.length > 0" class="content-images">
          <image 
            v-for="(img, idx) in content.images" 
            :key="idx"
            :src="img" 
            mode="aspectFill"
            class="content-image"
            @click="previewImage(img, content.images)"
          />
        </view>

        <!-- 操作栏 -->
        <view class="action-bar">
          <view class="action-item" @click="handleLike">
            <text :class="['icon', { liked: content?.isLiked }]">❤️</text>
            <text class="count">{{ content?.likeCount || 0 }}</text>
          </view>
          <view class="action-item" @click="handleFavorite">
            <text :class="['icon', { favorited: content?.isFavorited }]">⭐</text>
            <text class="count">{{ content?.favoriteCount || 0 }}</text>
          </view>
          <view class="action-item" @click="handleComment">
            <text class="icon">💬</text>
            <text class="count">{{ content?.commentCount || 0 }}</text>
          </view>
          <view class="action-item" @click="handleShare">
            <text class="icon">📤</text>
          </view>
        </view>

        <!-- 时间 -->
        <text class="time-text">{{ formatTime(content?.createTime) }}</text>
      </view>

      <!-- 评论区域 -->
      <view class="comments-section">
        <view class="section-title">评论</view>
        <view class="empty-comments" v-if="true">
          <text>暂无评论</text>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { useUserStore } from '../../stores/user'
import { contentApi, likeApi, favoriteApi, userApi } from '../../api/request'
import { onLoad } from '@dcloudio/uni-app'
import { checkLoginAndIntercept } from '../../utils/authGuard'

const userStore = useUserStore()

const contentId = ref(null)
const content = ref(null)
const loading = ref(false)

// 用户缓存
const userCache = ref(new Map())

const getUserAvatar = (userId) => {
  if (!userId) return '/static/default-avatar.png'
  const user = userCache.value.get(userId)
  return user?.avatar || '/static/default-avatar.png'
}

const getUserName = (userId) => {
  if (!userId) return '用户'
  const user = userCache.value.get(userId)
  return user?.nickname || '用户'
}

const getUserUsername = (userId) => {
  if (!userId) return ''
  const user = userCache.value.get(userId)
  return user?.username || ''
}

const loadUserProfile = async (userId) => {
  if (!userId || userCache.value.has(userId)) return
  
  try {
    const response = await userApi.getUserProfile(userId)
    console.log('详情页用户信息响应:', response)
    let user
    if (response && response.data) {
      if (response.data.data) {
        user = response.data.data
      } else if (response.data.id) {
        user = response.data
      } else {
        user = response.data
      }
    } else {
      user = response
    }
    if (user) {
      userCache.value.set(userId, user)
    }
  } catch (error) {
    console.error('加载用户信息失败:', error)
  }
}

const loadContentDetail = async () => {
  if (!contentId.value || loading.value) return
  
  loading.value = true
  
  try {
    const response = await contentApi.getContentDetail(contentId.value)
    console.log('内容详情响应:', response)
    
    let detail
    if (response && response.data) {
      if (response.data.data) {
        detail = response.data.data
      } else if (response.data.id) {
        detail = response.data
      } else {
        detail = response.data
      }
    } else {
      detail = response
    }
    
    content.value = detail
    
    // 加载作者信息
    if (detail && detail.userId) {
      await loadUserProfile(detail.userId)
    }
  } catch (error) {
    console.error('加载内容详情失败:', error)
    uni.showToast({
      title: error.message || '加载失败',
      icon: 'none'
    })
  } finally {
    loading.value = false
  }
}

const handleLike = async () => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleLike()
  })
  if (!canProceed) return
  
  if (!content.value) return
  
  try {
    if (content.value.isLiked) {
      await likeApi.unlikeContent(content.value.id)
      content.value.isLiked = false
      content.value.likeCount = Math.max(0, (content.value.likeCount || 0) - 1)
    } else {
      await likeApi.likeContent(content.value.id)
      content.value.isLiked = true
      content.value.likeCount = (content.value.likeCount || 0) + 1
    }
  } catch (error) {
    console.error('点赞失败:', error)
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

const handleFavorite = async () => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('favorite', () => {
    handleFavorite()
  })
  if (!canProceed) return
  
  if (!content.value) return
  
  try {
    if (content.value.isFavorited) {
      await favoriteApi.unfavoriteContent(content.value.id)
      content.value.isFavorited = false
      content.value.favoriteCount = Math.max(0, (content.value.favoriteCount || 0) - 1)
    } else {
      await favoriteApi.favoriteContent(content.value.id)
      content.value.isFavorited = true
      content.value.favoriteCount = (content.value.favoriteCount || 0) + 1
    }
  } catch (error) {
    console.error('收藏失败:', error)
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

const handleComment = () => {
  uni.showToast({
    title: '评论功能开发中',
    icon: 'none'
  })
}

const handleShare = () => {
  uni.share({
    provider: 'weixin',
    scene: 'WXSceneSession',
    type: 0,
    href: '',
    title: content.value?.text || '',
    summary: '',
    imageUrl: '',
    success: () => {
      uni.showToast({
        title: '分享成功',
        icon: 'success'
      })
    },
    fail: (err) => {
      console.error('分享失败:', err)
    }
  })
}

const previewImage = (current, urls) => {
  uni.previewImage({
    current: current,
    urls: urls
  })
}

const goToUserProfile = (userId) => {
  if (!userId) return
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${userId}`
  })
}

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
  return date.toLocaleDateString('zh-CN')
}

onLoad((options) => {
  if (options.id) {
    contentId.value = Number(options.id)
    loadContentDetail()
  }
})
</script>

<style lang="scss" scoped>
.detail-container {
  height: 100vh;
  background-color: #F8F8F8;
}

.detail-scroll {
  height: 100%;
  /* 隐藏滚动条 */
  ::-webkit-scrollbar {
    display: none;
    width: 0;
    height: 0;
  }
}

.content-card {
  background-color: #ffffff;
  margin: 0 0 20rpx 0;
  padding: 30rpx 20rpx;
  border-radius: 8rpx;
  width: 100%;
  box-sizing: border-box;
}

.user-info {
  display: flex;
  align-items: center;
  margin-bottom: 20rpx;
}

.avatar {
  width: 80rpx;
  height: 80rpx;
  border-radius: 8rpx;
  margin-right: 20rpx;
}

.user-details {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.nickname {
  font-size: 28rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 8rpx;
}

.username {
  font-size: 24rpx;
  color: #999;
}

.content-text {
  font-size: 30rpx;
  line-height: 1.6;
  color: #333;
  margin-bottom: 20rpx;
  word-break: break-word;
}

.content-images {
  display: flex;
  flex-wrap: wrap;
  gap: 10rpx;
  margin-bottom: 20rpx;
}

.content-image {
  width: 200rpx;
  height: 200rpx;
  border-radius: 8rpx;
}

.action-bar {
  display: flex;
  align-items: center;
  gap: 40rpx;
  margin-bottom: 20rpx;
}

.action-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
}

.icon {
  font-size: 36rpx;
  
  &.liked {
    color: #FF6B6B;
  }
  
  &.favorited {
    color: #FFD93D;
  }
}

.count {
  font-size: 24rpx;
  color: #999;
}

.time-text {
  font-size: 24rpx;
  color: #999;
}

.comments-section {
  background-color: #ffffff;
  padding: 30rpx 20rpx;
  border-radius: 8rpx;
}

.section-title {
  font-size: 32rpx;
  font-weight: bold;
  color: #333;
  margin-bottom: 20rpx;
}

.empty-comments {
  text-align: center;
  padding: 60rpx 0;
  color: #999;
  font-size: 28rpx;
}
</style>

