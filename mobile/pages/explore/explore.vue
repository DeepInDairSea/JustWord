<template>
  <view class="explore-container">
    <!-- 标签切换 -->
    <view class="tabs">
      <view 
        class="tab-item"
        :class="{ active: activeTab === 'hot' }"
        @click="switchTab('hot')"
      >
        <text>🔥 热点排行</text>
      </view>
      <view 
        class="tab-item"
        :class="{ active: activeTab === 'authors' }"
        @click="switchTab('authors')"
      >
        <text>👥 热门作者</text>
      </view>
    </view>

    <!-- 热点排行内容 -->
    <view v-if="activeTab === 'hot'" class="tab-content">
      <scroll-view 
        class="content-list" 
        scroll-y 
        @scrolltolower="loadMore"
        refresher-enabled
        @refresherrefresh="refresh"
        :refresher-triggered="refreshing"
      >
        <view 
          v-for="(item, index) in hotContents" 
          :key="item.id" 
          class="content-card ranking-card"
        >
          <!-- 排名标识 -->
          <view class="ranking-badge" :class="getRankingClass(index)">
            <text class="ranking-number">{{ index + 1 }}</text>
          </view>
          
          <!-- 用户信息 -->
          <view class="user-info" @click.stop="goToUserProfile(item.userId)">
            <image 
              class="avatar" 
              :src="getUserAvatar(item.userId)" 
              mode="aspectFill"
            />
            <view class="user-details">
              <text class="nickname">{{ getUserName(item.userId) }}</text>
              <text class="username">@{{ getUserUsername(item.userId) }}</text>
            </view>
          </view>

          <!-- 内容 -->
          <view class="content-text">
            <text>{{ item.text }}</text>
          </view>

          <!-- 图片 -->
          <view v-if="item.images && item.images.length > 0" class="content-images">
            <image 
              v-for="(img, idx) in item.images" 
              :key="idx"
              :src="img" 
              mode="aspectFill"
              class="content-image"
              @click.stop="previewImage(img, item.images)"
            />
          </view>

          <!-- 操作栏 -->
          <view class="action-bar">
            <view class="action-item" @click.stop="handleLike(item)">
              <text :class="['icon', { liked: item.isLiked }]">❤️</text>
              <text class="count">{{ item.likeCount || 0 }}</text>
            </view>
            <view class="action-item" @click.stop="handleFavorite(item)">
              <text :class="['icon', { favorited: item.isFavorited }]">⭐</text>
              <text class="count">{{ item.favoriteCount || 0 }}</text>
            </view>
            <view class="action-item" @click.stop="handleComment(item)">
              <text class="icon">💬</text>
              <text class="count">{{ item.commentCount || 0 }}</text>
            </view>
          </view>

          <!-- 时间 -->
          <text class="time-text">{{ formatTime(item.createTime) }}</text>
        </view>

        <!-- 未登录提示 -->
        <view v-if="!userStore.isLoggedIn" class="login-prompt">
          <text class="prompt-icon">🔐</text>
          <text class="prompt-text">登录后查看更多精彩内容</text>
          <button class="prompt-btn" @click="goToLogin">立即登录</button>
        </view>
        
        <!-- 空状态提示 -->
        <view v-else-if="!loading && hotContents.length === 0" class="empty-state">
          <text class="empty-icon">📭</text>
          <text class="empty-text">暂无热门内容</text>
        </view>

        <!-- 加载更多提示 -->
        <view v-if="loading" class="loading-more">
          <text>加载中...</text>
        </view>
        <view v-if="noMore && hotContents.length > 0" class="no-more">
          <text>没有更多了</text>
        </view>
      </scroll-view>
    </view>

    <!-- 热门作者内容 -->
    <view v-if="activeTab === 'authors'" class="tab-content">
      <scroll-view class="author-list" scroll-y>
        <view 
          v-for="author in activeAuthors" 
          :key="author.userId || author.id"
          class="author-item"
          @click="goToUserProfile(author.userId || author.id)"
        >
          <image 
            class="author-avatar" 
            :src="author.avatar || '/static/default-avatar.png'" 
            mode="aspectFill" 
          />
          <view class="author-info">
            <text class="author-name">{{ author.nickname || '匿名用户' }}</text>
            <text class="author-desc">{{ author.bio || '暂无简介' }}</text>
          </view>
        </view>
        <view v-if="activeAuthors.length === 0 && !loadingAuthors" class="empty-authors">
          <text>暂无活跃作者</text>
        </view>
      </scroll-view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'
import { contentApi, trendApi, likeApi, favoriteApi, userApi } from '../../api/request'

const userStore = useUserStore()

// 状态
const activeTab = ref('hot')
const hotContents = ref([])
const activeAuthors = ref([])
const loading = ref(false)
const loadingAuthors = ref(false)
const refreshing = ref(false)
const noMore = ref(false)
const page = ref(1)
const pageSize = ref(10)

// 用户缓存
const userCache = ref(new Map())

// 切换标签
const switchTab = (tab) => {
  activeTab.value = tab
  if (tab === 'hot' && hotContents.value.length === 0) {
    loadHotContents(true)
  } else if (tab === 'authors' && activeAuthors.value.length === 0) {
    loadActiveAuthors()
  }
}

// 获取排名样式类
const getRankingClass = (index) => {
  if (index === 0) return 'ranking-gold'
  if (index === 1) return 'ranking-silver'
  if (index === 2) return 'ranking-bronze'
  return 'ranking-normal'
}

// 获取用户信息
const getUserAvatar = (userId) => {
  const user = userCache.value.get(userId)
  return user?.avatar || '/static/default-avatar.png'
}

const getUserName = (userId) => {
  const user = userCache.value.get(userId)
  return user?.nickname || '匿名用户'
}

const getUserUsername = (userId) => {
  const user = userCache.value.get(userId)
  return user?.username || 'anonymous'
}

// 批量加载用户信息
const loadUserProfiles = async (userIds) => {
  if (!userIds || userIds.length === 0) return
  
  // 过滤掉已经缓存的用户
  const needLoad = userIds.filter(id => !userCache.value.has(id))
  if (needLoad.length === 0) return
  
  try {
    const response = await userApi.batchGetUserProfiles(needLoad)
    const users = response.data?.data || response.data || []
    if (Array.isArray(users)) {
      users.forEach(user => {
        if (user && user.id) {
          userCache.value.set(user.id, user)
        }
      })
    }
  } catch (error) {
    console.warn('批量加载用户信息失败:', error)
  }
}

// 加载热门内容
const loadHotContents = async (reset = false) => {
  if (loading.value) return
  
  loading.value = true
  
  try {
    if (reset) {
      page.value = 1
      noMore.value = false
    }

    // 使用今日热点接口（按最近一天访问量排序）
    const response = await trendApi.getHotContentsToday(pageSize.value)
    const data = response.data?.data || response.data
    // 今日热点接口直接返回数组
    const list = Array.isArray(data) ? data : (data?.records || data?.list || [])

    // 批量加载用户信息
    const userIds = [...new Set(list.map(item => item.userId))]
    await loadUserProfiles(userIds)

    // 批量检查点赞和收藏状态
    if (userStore.isLoggedIn && list.length > 0) {
      const contentIds = list.map(item => item.id)
      try {
        const statusResponse = await contentApi.batchCheckStatus(contentIds)
        const statusData = statusResponse.data?.data || statusResponse.data
        if (statusData) {
          list.forEach(item => {
            item.isLiked = statusData.likeStatus?.[item.id] || false
            item.isFavorited = statusData.favoriteStatus?.[item.id] || false
          })
        }
      } catch (error) {
        console.warn('批量检查状态失败:', error)
      }
    }

    if (reset) {
      hotContents.value = list
    } else {
      hotContents.value = [...hotContents.value, ...list]
    }

    if (list.length < pageSize.value) {
      noMore.value = true
    } else {
      page.value++
    }
  } catch (error) {
    console.error('加载热门内容失败:', error)
  } finally {
    loading.value = false
    refreshing.value = false
  }
}

// 加载热门作者（使用今日热门作者接口，按最近一天访问量排序）
const loadActiveAuthors = async () => {
  if (loadingAuthors.value) return
  
  loadingAuthors.value = true
  
  try {
    // 使用今日热门作者接口（按最近一天访问量排序）
    const response = await trendApi.getHotAuthorsToday(10)
    const data = response.data?.data || response.data
    let authors = Array.isArray(data) ? data : []
    
    // 批量加载用户信息
    const userIds = [...new Set(authors.map(a => a.userId).filter(id => id))]
    await loadUserProfiles(userIds)
    
    // 合并用户信息到作者列表
    authors = authors.map(author => {
      const userId = author.userId
      const userInfo = userCache.value.get(userId)
      return {
        ...author,
        userId,
        nickname: userInfo?.nickname || '匿名用户',
        avatar: userInfo?.avatar || '/static/default-avatar.png',
        bio: userInfo?.bio || '暂无简介',
        totalViewCount: author.totalViewCount || 0,
        contentCount: author.contentCount || 0
      }
    })
    
    activeAuthors.value = authors
  } catch (error) {
    console.warn('加载热门作者失败:', error.message || error)
    activeAuthors.value = []
  } finally {
    loadingAuthors.value = false
  }
}

// 操作处理
const handleLike = async (item) => {
  // 检查登录状态并拦截
  const { checkLoginAndIntercept } = await import('../../utils/authGuard')
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleLike(item)
  })
  if (!canProceed) return

  console.log('=== 点赞操作 ===')
  console.log('内容ID:', item.id)
  console.log('当前状态:', item.isLiked)
  console.log('用户信息:', userStore.user)

  try {
    if (item.isLiked) {
      console.log('取消点赞...')
      await likeApi.unlikeContent(item.id)
      item.isLiked = false
      item.likeCount = Math.max(0, (item.likeCount || 0) - 1)
      console.log('取消点赞成功')
    } else {
      console.log('添加点赞...')
      await likeApi.likeContent(item.id)
      item.isLiked = true
      item.likeCount = (item.likeCount || 0) + 1
      console.log('添加点赞成功')
    }
  } catch (error) {
    console.error('点赞失败:', error)
    console.error('错误详情:', error.message || error)
    const errorMessage = error.message || '操作失败'
    uni.showToast({
      title: errorMessage.length > 20 ? '操作失败' : errorMessage,
      icon: 'none',
      duration: 2000
    })
  }
}

const handleFavorite = async (item) => {
  // 检查登录状态并拦截
  const { checkLoginAndIntercept } = await import('../../utils/authGuard')
  const canProceed = await checkLoginAndIntercept('favorite', () => {
    handleFavorite(item)
  })
  if (!canProceed) return

  console.log('=== 收藏操作 ===')
  console.log('内容ID:', item.id)
  console.log('当前状态:', item.isFavorited)
  console.log('用户信息:', userStore.user)

  try {
    if (item.isFavorited) {
      console.log('取消收藏...')
      await favoriteApi.unfavoriteContent(item.id)
      item.isFavorited = false
      item.favoriteCount = Math.max(0, (item.favoriteCount || 0) - 1)
      console.log('取消收藏成功')
    } else {
      console.log('添加收藏...')
      await favoriteApi.favoriteContent(item.id)
      item.isFavorited = true
      item.favoriteCount = (item.favoriteCount || 0) + 1
      console.log('添加收藏成功')
    }
  } catch (error) {
    console.error('收藏失败:', error)
    console.error('错误详情:', error.message || error)
    const errorMessage = error.message || '操作失败'
    uni.showToast({
      title: errorMessage.length > 20 ? '操作失败' : errorMessage,
      icon: 'none',
      duration: 2000
    })
  }
}

const handleComment = (item) => {
  uni.showToast({
    title: '评论功能开发中',
    icon: 'none'
  })
}

const goToDetail = (contentId) => {
  uni.navigateTo({
    url: `/pages/detail/detail?id=${contentId}`
  })
}

const goToLogin = () => {
  uni.reLaunch({
    url: '/pages/login/login'
  })
}

const goToUserProfile = (userId) => {
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${userId}`
  })
}

const previewImage = (current, urls) => {
  uni.previewImage({
    current,
    urls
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
  return date.toLocaleDateString()
}

const loadMore = () => {
  if (!noMore.value && !loading.value) {
    loadHotContents()
  }
}

const refresh = () => {
  refreshing.value = true
  loadHotContents(true)
}

onLoad(() => {
  console.log('=== 发现页 onLoad ===')
})

onShow(() => {
  console.log('=== 发现页 onShow ===')
  if (activeTab.value === 'hot') {
    loadHotContents(true)
  } else {
    // 热门作者从热门内容中提取，所以需要先加载热门内容
    if (hotContents.value.length === 0) {
      loadHotContents(true).then(() => {
        loadActiveAuthors()
      })
    } else {
      loadActiveAuthors()
    }
  }
})
</script>

<style lang="scss" scoped>
.explore-container {
  padding: 20rpx;
  background-color: #F8F8F8;
  min-height: 100vh;
}

.tabs {
  display: flex;
  background-color: #ffffff;
  border-radius: 8rpx;
  padding: 8rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.tab-item {
  flex: 1;
  padding: 20rpx 0;
  text-align: center;
  font-size: 28rpx;
  color: #999;
  border-radius: 8rpx;
  transition: all 0.3s;
  
  &.active {
    background-color: #2563EB;
    color: #ffffff;
    font-weight: 600;
  }
}

.tab-content {
  flex: 1;
}

.content-list {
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
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
  width: 100%;
  box-sizing: border-box;
}

.ranking-card {
  position: relative;
  padding-left: 80rpx;
}

.ranking-badge {
  position: absolute;
  left: 20rpx;
  top: 30rpx;
  width: 48rpx;
  height: 48rpx;
  border-radius: 8rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: bold;
  font-size: 24rpx;
}

.ranking-number {
  color: #ffffff;
  font-size: 28rpx;
  font-weight: 700;
}

.ranking-gold {
  background: linear-gradient(135deg, #FFD700 0%, #FFA500 100%);
}

.ranking-silver {
  background: linear-gradient(135deg, #C0C0C0 0%, #A9A9A9 100%);
}

.ranking-bronze {
  background: linear-gradient(135deg, #CD7F32 0%, #8B4513 100%);
}

.ranking-normal {
  background-color: #E5E5E5;
  
  .ranking-number {
    color: #666;
  }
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
  margin-bottom: 4rpx;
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
  margin-bottom: 10rpx;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
}

.icon {
  font-size: 32rpx;
  
  &.liked {
    color: #ff4757;
  }
  
  &.favorited {
    color: #ffa502;
  }
}

.count {
  font-size: 24rpx;
  color: #999;
}

.time-text {
  font-size: 22rpx;
  color: #999;
}

.empty-state,
.empty-authors {
  text-align: center;
  padding: 60rpx 20rpx;
  color: #999;
}

.empty-icon {
  font-size: 120rpx;
  display: block;
  margin-bottom: 20rpx;
}

.loading-more,
.no-more {
  text-align: center;
  padding: 20rpx;
  color: #999;
  font-size: 24rpx;
}

.author-list {
  /* 隐藏滚动条 */
  ::-webkit-scrollbar {
    display: none;
    width: 0;
    height: 0;
  }
}

.author-item {
  display: flex;
  align-items: center;
  padding: 24rpx 20rpx;
  background-color: #ffffff;
  border-radius: 8rpx;
  margin-bottom: 20rpx;
  box-shadow: 0 2rpx 8rpx rgba(0, 0, 0, 0.05);
}

.author-avatar {
  width: 96rpx;
  height: 96rpx;
  border-radius: 8rpx;
  margin-right: 20rpx;
  flex-shrink: 0;
}

.author-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.author-name {
  font-size: 30rpx;
  font-weight: 500;
  color: #333;
  margin-bottom: 8rpx;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.author-desc {
  font-size: 24rpx;
  color: #999;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
</style>
