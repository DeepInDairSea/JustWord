<template>
  <view class="container">
    <!-- 调试信息面板（开发环境显示） -->
    <view class="debug-panel" v-if="showDebug">
      <text class="debug-title">🔍 调试信息</text>
      <text>页面已加载: ✅</text>
      <text>内容数量: {{ contentList.length }}</text>
      <text>加载状态: {{ loading ? '加载中...' : '空闲' }}</text>
      <text>API地址: {{ apiUrl }}</text>
      <text>错误信息: {{ errorMsg || '无' }}</text>
      <button @click="testLoad" size="mini" type="primary">测试加载</button>
    </view>
    
    <!-- 顶部搜索栏 -->
    <view class="search-bar">
      <input 
        class="search-input" 
        placeholder="搜索内容..." 
        v-model="searchKeyword"
        @confirm="handleSearch"
        @focus="showSearchPage"
      />
      <text class="search-icon">🔍</text>
    </view>

    <!-- 内容流 -->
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
        @click="goToDetail(item.id)"
      >
        <!-- 用户信息 -->
        <view class="user-info">
          <image 
            class="avatar" 
            :src="getUserAvatar(item.userId)" 
            mode="aspectFill"
            @click.stop="goToUserProfile(item.userId)"
          />
          <view class="user-details">
            <text class="nickname">{{ getUserName(item.userId) }}</text>
            <text class="username">@{{ getUserUsername(item.userId) }}</text>
          </view>
          <view class="follow-btn" v-if="!isSelf(item.userId)" @click.stop="handleFollow(item.userId)">
            <text :class="['follow-text', { following: isFollowing(item.userId) }]">
              {{ isFollowing(item.userId) ? '已关注' : '关注' }}
            </text>
          </view>
        </view>

        <!-- 内容 -->
        <view class="content-text">
          <text v-if="item.highlightedText" v-html="item.highlightedText"></text>
          <text v-else>{{ item.text }}</text>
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
          <view class="action-item" @click.stop="handleShare(item)">
            <text class="icon">📤</text>
          </view>
        </view>

        <!-- 时间 -->
        <text class="time-text">{{ formatTime(item.createTime) }}</text>
      </view>

      <!-- 空状态提示 -->
      <view v-if="!loading && contentList.length === 0" class="empty-state">
        <text class="empty-icon">📭</text>
        <text class="empty-text">暂无内容</text>
        <text class="empty-hint" v-if="errorMsg">错误: {{ errorMsg }}</text>
        <button @click="testLoad" size="mini" type="primary" style="margin-top: 20rpx;">重新加载</button>
      </view>

      <!-- 加载更多提示 -->
      <view v-if="loading" class="loading-more">
        <text>加载中...</text>
      </view>
      <view v-if="noMore && contentList.length > 0" class="no-more">
        <text>没有更多了</text>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onLoad, onShow, onReady } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'
import { contentApi, likeApi, favoriteApi, userApi } from '../../api/request'
import { checkLoginAndIntercept } from '../../utils/authGuard'

const userStore = useUserStore()

// 状态
const contentList = ref([])
const searchKeyword = ref('')
const page = ref(1)
const pageSize = ref(10)
const loading = ref(false)
const noMore = ref(false)
const refreshing = ref(false)

// 调试信息
const showDebug = ref(false) // 生产环境关闭调试面板
const apiUrl = ref('http://192.168.0.105:7070/api')
const errorMsg = ref('')

// 测试加载函数
const testLoad = () => {
  console.log('手动测试加载')
  loadContent(true)
}

// 用户信息缓存
const userCache = ref(new Map())

// 加载内容
const loadContent = async (reset = false) => {
  if (loading.value) return
  
  console.log('=== 开始加载内容 ===')
  console.log('重置:', reset, '页码:', page.value)
  
  loading.value = true
  
  try {
    if (reset) {
      page.value = 1
      noMore.value = false
    }

    console.log('发送请求:', { page: page.value, pageSize: pageSize.value })
    const response = await contentApi.getContentList(page.value, pageSize.value)
    console.log('收到响应:', response)
    console.log('响应数据类型:', typeof response.data)
    console.log('响应数据是否为数组:', Array.isArray(response.data))
    
    // 处理多种数据格式：
    // 1. { code: 200, data: { records: [...] } } - 标准格式
    // 2. { code: 200, data: { list: [...] } } - 列表格式
    // 3. { code: 200, data: [...] } - 直接数组
    // 4. [...] - 直接返回数组
    let data = response.data
    if (data && typeof data === 'object' && !Array.isArray(data)) {
      data = data.data || data
    }
    console.log('解析后的数据:', data)
    console.log('解析后数据类型:', typeof data)
    console.log('解析后数据是否为数组:', Array.isArray(data))
    
    // 提取列表
    let list = []
    if (Array.isArray(data)) {
      list = data
    } else if (data && typeof data === 'object') {
      list = data.records || data.list || data.data || []
    }
    console.log('内容列表:', list, '数量:', list.length)

    if (reset) {
      contentList.value = list
    } else {
      contentList.value = [...contentList.value, ...list]
    }

    // 批量加载用户信息
    const userIds = [...new Set(list.map(item => item.userId).filter(id => id))]
    await loadUserProfiles(userIds)

    // 批量检查点赞和收藏状态
    if (userStore.isLoggedIn) {
      const contentIds = list.map(item => item.id)
      await checkContentStatus(contentIds)
    }

    if (list.length < pageSize.value) {
      noMore.value = true
    } else {
      page.value++
    }
  } catch (error) {
    console.error('=== 加载内容失败 ===')
    console.error('错误信息:', error)
    console.error('错误详情:', {
      message: error.message,
      response: error.response,
      data: error.data
    })
    
    // 保存错误信息用于显示
    errorMsg.value = error.message || '加载失败'
    if (error.response) {
      errorMsg.value += ` (状态码: ${error.response.statusCode})`
    } else if (error.errMsg) {
      errorMsg.value = error.errMsg
    }
    
    uni.showToast({
      title: error.message || '加载失败',
      icon: 'none',
      duration: 3000
    })
  } finally {
    loading.value = false
    refreshing.value = false
    console.log('=== 加载完成 ===')
  }
}

// 加载用户信息
const loadUserProfiles = async (userIds) => {
  if (userIds.length === 0) return

  try {
    const response = await userApi.batchGetUserProfiles(userIds)
    const data = response.data?.data || response.data
    const users = Array.isArray(data) ? data : []

    users.forEach(user => {
      userCache.value.set(user.id, user)
    })
  } catch (error) {
    console.warn('加载用户信息失败:', error)
  }
}

// 检查内容状态（点赞、收藏）
const checkContentStatus = async (contentIds) => {
  if (contentIds.length === 0) return

  try {
    const [likedRes, favoritedRes] = await Promise.all([
      likeApi.batchCheckLiked(contentIds),
      favoriteApi.batchCheckFavorited(contentIds)
    ])

    const likedMap = likedRes.data?.data || {}
    const favoritedMap = favoritedRes.data?.data || {}

    contentList.value.forEach(item => {
      item.isLiked = !!likedMap[item.id]
      item.isFavorited = !!favoritedMap[item.id]
    })
  } catch (error) {
    console.warn('检查内容状态失败:', error)
  }
}

// 刷新
const refresh = () => {
  refreshing.value = true
  loadContent(true)
}

// 加载更多
const loadMore = () => {
  if (!noMore.value && !loading.value) {
    loadContent()
  }
}

// 获取用户信息
const getUserAvatar = (userId) => {
  const user = userCache.value.get(userId)
  return user?.avatar || '/static/default-avatar.png'
}

const getUserName = (userId) => {
  const user = userCache.value.get(userId)
  return user?.nickname || `用户${userId}`
}

const getUserUsername = (userId) => {
  const user = userCache.value.get(userId)
  return user?.username || `user_${userId}`
}

// 判断是否是自己
const isSelf = (userId) => {
  return userStore.user?.id === userId
}

// 判断是否关注
const isFollowing = (userId) => {
  const user = userCache.value.get(userId)
  return user?.isFollowing || false
}

// 关注/取消关注
const handleFollow = async (userId) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('follow', () => {
    handleFollow(userId)
  })
  if (!canProceed) return

  try {
    const user = userCache.value.get(userId)
    const isFollowing = user?.isFollowing || false

    if (isFollowing) {
      await userApi.unfollowUser(userId)
      user.isFollowing = false
    } else {
      await userApi.followUser(userId)
      user.isFollowing = true
    }

    userCache.value.set(userId, user)
    uni.showToast({
      title: isFollowing ? '已取消关注' : '关注成功',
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

// 点赞
const handleLike = async (item) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleLike(item)
  })
  if (!canProceed) return

  try {
    if (item.isLiked) {
      await likeApi.unlikeContent(item.id)
      item.isLiked = false
      item.likeCount = Math.max(0, (item.likeCount || 0) - 1)
    } else {
      await likeApi.likeContent(item.id)
      item.isLiked = true
      item.likeCount = (item.likeCount || 0) + 1
    }
  } catch (error) {
    console.error('点赞失败:', error)
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

// 收藏
const handleFavorite = async (item) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('favorite', () => {
    handleFavorite(item)
  })
  if (!canProceed) return

  try {
    if (item.isFavorited) {
      await favoriteApi.unfavoriteContent(item.id)
      item.isFavorited = false
      item.favoriteCount = Math.max(0, (item.favoriteCount || 0) - 1)
    } else {
      await favoriteApi.favoriteContent(item.id)
      item.isFavorited = true
      item.favoriteCount = (item.favoriteCount || 0) + 1
    }
  } catch (error) {
    console.error('收藏失败:', error)
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

// 评论
const handleComment = (item) => {
  // TODO: 跳转到评论页面
  uni.showToast({
    title: '评论功能开发中',
    icon: 'none'
  })
}

// 分享
const handleShare = (item) => {
  uni.share({
    provider: 'weixin',
    scene: 'WXSceneSession',
    type: 0,
    href: `https://your-domain.com/content/${item.id}`,
    title: '只言',
    summary: item.text,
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

// 预览图片
const previewImage = (current, urls) => {
  uni.previewImage({
    current,
    urls
  })
}

// 跳转到详情
const goToDetail = (contentId) => {
  uni.navigateTo({
    url: `/pages/detail/detail?id=${contentId}`
  })
}

// 跳转到用户主页
const goToUserProfile = (userId) => {
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${userId}`
  })
}

// 搜索
const handleSearch = () => {
  if (!searchKeyword.value.trim()) {
    uni.showToast({
      title: '请输入搜索关键词',
      icon: 'none'
    })
    return
  }

  // TODO: 跳转到搜索页面
  uni.navigateTo({
    url: `/pages/search/search?keyword=${encodeURIComponent(searchKeyword.value)}`
  })
}

const showSearchPage = () => {
  uni.navigateTo({
    url: '/pages/search/search'
  })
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
  return date.toLocaleDateString('zh-CN')
}

// 页面生命周期
onLoad(() => {
  console.log('=== 首页 onLoad ===')
  console.log('用户登录状态:', userStore.isLoggedIn)
  console.log('用户信息:', userStore.user)
  console.log('页面路径:', 'pages/index/index')
  
  // 清除之前的错误信息
  errorMsg.value = ''
  
  // 强制显示测试信息
  console.log('showDebug 值:', showDebug.value)
  console.log('contentList 长度:', contentList.value.length)
})

onReady(() => {
  console.log('=== 首页 onReady ===')
  
  // 检查登录状态
  if (!userStore.isLoggedIn) {
    uni.showModal({
      title: '提示',
      content: '请先登录',
      showCancel: false,
      confirmText: '去登录',
      success: (res) => {
        if (res.confirm) {
          uni.switchTab({
            url: '/pages/profile/profile'
          }).catch(() => {
            uni.navigateTo({
              url: '/pages/login/login'
            })
          })
        }
      }
    })
    return
  }
  
  // 显示页面加载提示
  uni.showToast({
    title: '页面加载中...',
    icon: 'loading',
    duration: 1000
  })
  
  // 延迟加载，确保页面渲染完成
  setTimeout(() => {
    loadContent(true)
  }, 500)
})

onShow(() => {
  console.log('=== 首页 onShow ===')
  // 页面显示时，如果列表为空，重新加载
  if (contentList.value.length === 0 && !loading.value) {
    loadContent(true)
  }
})
</script>

<style lang="scss" scoped>
.container {
  background-color: #F8F8F8;
  min-height: 100vh;
  width: 100%;
}

// 调试面板样式
.debug-panel {
  background-color: #fff3cd;
  border: 2rpx solid #ffc107;
  border-radius: 8rpx;
  padding: 20rpx;
  margin: 20rpx;
  font-size: 24rpx;
  line-height: 1.6;
  
  .debug-title {
    font-weight: bold;
    font-size: 28rpx;
    color: #856404;
    display: block;
    margin-bottom: 10rpx;
  }
  
  text {
    display: block;
    color: #856404;
    margin: 5rpx 0;
  }
  
  button {
    margin-top: 10rpx;
  }
}

.search-bar {
  position: sticky;
  top: 0;
  z-index: 100;
  background-color: #ffffff;
  padding: 20rpx;
  display: flex;
  align-items: center;
  border-bottom: 1rpx solid #E5E5E5;
}

.search-input {
  flex: 1;
  height: 60rpx;
  background-color: #F5F5F5;
  border-radius: 30rpx;
  padding: 0 30rpx;
  font-size: 28rpx;
}

.search-icon {
  margin-left: 20rpx;
  font-size: 32rpx;
}

.content-list {
  height: calc(100vh - 120rpx);
  padding: 0 20rpx;
  box-sizing: border-box;
  /* 隐藏滚动条 */
  ::-webkit-scrollbar {
    display: none;
    width: 0;
    height: 0;
  }
}

// 空状态样式
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 100rpx 40rpx;
  text-align: center;
  
  .empty-icon {
    font-size: 120rpx;
    margin-bottom: 20rpx;
  }
  
  .empty-text {
    font-size: 32rpx;
    color: #999;
    margin-bottom: 10rpx;
  }
  
  .empty-hint {
    font-size: 24rpx;
    color: #f56c6c;
    margin-top: 10rpx;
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

.follow-btn {
  padding: 10rpx 30rpx;
  border-radius: 30rpx;
  background-color: #2563EB;
}

.follow-text {
  font-size: 24rpx;
  color: #ffffff;
  
  &.following {
    background-color: transparent;
    color: #999;
    border: 1rpx solid #E5E5E5;
  }
}

.content-text {
  font-size: 30rpx;
  line-height: 1.6;
  color: #333;
  margin-bottom: 20rpx;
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
  padding: 20rpx 0;
  border-top: 1rpx solid #F5F5F5;
  margin-top: 20rpx;
}

.action-item {
  display: flex;
  align-items: center;
  margin-right: 40rpx;
}

.icon {
  font-size: 36rpx;
  margin-right: 10rpx;
  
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
  font-size: 22rpx;
  color: #999;
}

.loading-more,
.no-more {
  text-align: center;
  padding: 40rpx;
  color: #999;
  font-size: 24rpx;
}
</style>


