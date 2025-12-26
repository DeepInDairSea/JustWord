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
      >
        <!-- 用户信息区 -->
        <view class="user-info-header">
          <image 
            class="user-avatar" 
            :src="getUserAvatar(item.userId)" 
            mode="aspectFill"
            @click.stop="goToUserProfile(item.userId)"
          />
          <view class="user-meta">
            <text class="user-name" @click.stop="goToUserProfile(item.userId)">{{ getUserName(item.userId) }}</text>
            <text class="publish-time">{{ formatTime(item.createTime) }}</text>
          </view>
        </view>

        <!-- 内容主体区 -->
        <view class="content-body" @click="goToDetail(item.id)">
          <!-- 标题（如果存在） -->
          <text v-if="item.title" class="content-title">{{ item.title }}</text>
          
          <!-- 正文（支持展开/收起） -->
          <view class="content-text-wrapper">
            <text 
              class="content-text" 
              :class="{ 'text-collapsed': !item.isExpanded && shouldCollapse(item.text || '') }"
            >
              <text v-if="item.highlightedText" v-html="item.highlightedText"></text>
              <text v-else>{{ item.text }}</text>
            </text>
            <text 
              v-if="shouldCollapse(item.text)" 
              class="expand-toggle"
              @click.stop="toggleExpand(item)"
            >
              {{ item.isExpanded ? '收起' : '展开' }}
            </text>
          </view>

          <!-- 图片（最多9张，自适应布局） -->
          <view 
            v-if="item.images && item.images.length > 0" 
            class="content-images-grid"
            :class="getImageContainerClass(item.images.length)"
          >
            <view 
              v-for="(img, idx) in item.images.slice(0, 9)" 
              :key="idx"
              class="image-item"
              :class="getImageClass(item.images.length, idx)"
              @click.stop="previewImage(img, item.images)"
            >
              <image 
                :src="img" 
                mode="aspectFill"
                class="content-image"
              />
              <view v-if="item.images.length > 9 && idx === 8" class="image-more">
                <text>+{{ item.images.length - 9 }}</text>
              </view>
            </view>
          </view>
        </view>

        <!-- 互动操作区 -->
        <view class="action-bar">
          <view 
            class="action-item" 
            :class="{ 'active': item.isLiked }"
            @click.stop="handleLike(item)"
          >
            <text class="action-icon">👍</text>
            <text class="action-count">{{ formatCount(item.likeCount) }}</text>
          </view>
          <view 
            class="action-item" 
            :class="{ 'active': item.isFavorited }"
            @click.stop="handleFavorite(item)"
          >
            <text class="action-icon">⭐</text>
            <text class="action-count">{{ formatCount(item.favoriteCount) }}</text>
          </view>
          <view 
            class="action-item"
            @click.stop="handleComment(item)"
          >
            <text class="action-icon">💬</text>
            <text class="action-count">{{ formatCount(item.commentCount) }}</text>
          </view>
          <view 
            class="action-item action-share"
            @click.stop="handleShare(item)"
          >
            <text class="action-icon">📤</text>
          </view>
        </view>

        <!-- 评论预览区域 -->
        <view class="comment-preview-section">
          <!-- 评论数量提示 -->
          <view v-if="item.commentCount > 0" class="comment-count-hint">
            <text class="comment-count-text">{{ item.commentCount }} 条评论</text>
            <text 
              v-if="!item.commentsExpanded && item.commentCount > 2"
              class="view-all-comments"
              @click.stop="expandComments(item)"
            >
              查看全部评论
            </text>
          </view>
          <text v-else class="no-comments-hint">暂无评论，快来抢沙发！</text>

          <!-- 最新评论预览（最多2条） -->
          <view 
            v-if="item.latestComments && item.latestComments.length > 0 && !item.commentsExpanded"
            class="latest-comments-preview"
          >
            <view 
              v-for="comment in item.latestComments" 
              :key="comment.id"
              class="comment-preview-item"
              @click.stop="expandComments(item)"
            >
              <text class="comment-preview-author">{{ getUserName(comment.userId) }}</text>
              <text class="comment-preview-text">: {{ comment.text }}</text>
            </view>
          </view>

          <!-- 展开的评论列表 -->
          <view v-if="item.commentsExpanded" class="comments-expanded">
            <!-- 评论输入框（全局唯一，带展开动画） -->
            <view 
              v-if="item.showCommentInput && userStore.isLoggedIn"
              class="comment-input-wrapper"
              :class="{ 'expanded': item.showCommentInput }"
            >
              <view 
                class="comment-input-inline"
                :style="{ transform: `translateY(${commentInputOffset}px)` }"
              >
                <image 
                  class="comment-input-avatar" 
                  :src="userStore.user?.avatar || '/static/default-avatar.png'" 
                  mode="aspectFill"
                />
                <input 
                  class="comment-input-field" 
                  v-model="item.commentInputText"
                  placeholder="说点什么…"
                  maxlength="500"
                  @focus="handleCommentInputFocus(item)"
                  @blur="handleCommentInputBlur"
                  @confirm="sendComment(item)"
                />
                <view 
                  class="comment-send-inline" 
                  :class="{ disabled: !item.commentInputText?.trim() || sendingComment }"
                  @click.stop="sendComment(item)"
                >
                  <text>发送</text>
                </view>
                <view 
                  class="comment-cancel-inline"
                  @click.stop="cancelComment(item)"
                >
                  <text>取消</text>
                </view>
              </view>
            </view>

            <!-- 评论列表 -->
            <view class="comments-list">
              <view 
                v-for="comment in (commentLists.get(item.id) || [])" 
                :key="comment.id"
                class="comment-item-inline"
              >
                <image 
                  class="comment-avatar-inline" 
                  :src="getUserAvatar(comment.userId)" 
                  mode="aspectFill"
                  @click.stop="goToUserProfile(comment.userId)"
                />
                <view class="comment-content-inline">
                  <view class="comment-header-inline">
                    <text class="comment-author-inline">{{ getUserName(comment.userId) }}</text>
                    <text class="comment-time-inline">{{ formatTime(comment.createTime) }}</text>
                  </view>
                  <text class="comment-text-inline">{{ comment.text }}</text>
                  <view class="comment-actions-inline">
                    <view 
                      class="comment-action-btn"
                      :class="{ 'active': comment.isLiked }"
                      @click.stop="handleCommentLike(comment, item.id)"
                    >
                      <text class="action-icon-small">👍</text>
                      <text class="action-count-small">{{ comment.likeCount || 0 }}</text>
                    </view>
                    <view 
                      class="comment-action-btn"
                      @click.stop="showReplyInput(item, comment)"
                    >
                      <text class="action-icon-small">💬</text>
                      <text class="action-text-small">回复</text>
                    </view>
                  </view>

                  <!-- 回复输入框 -->
                  <view v-if="item.replyingTo === comment.id" class="reply-input-inline">
                    <text class="reply-prefix">@{{ getUserName(comment.userId) }}</text>
                    <input 
                      class="reply-input-field" 
                      v-model="item.replyInputText"
                      placeholder="写下你的回复..."
                      maxlength="500"
                      @focus="handleReplyInputFocus(item)"
                      @blur="handleReplyInputBlur"
                      @confirm="sendReply(item, comment)"
                    />
                    <view 
                      class="reply-send-btn" 
                      :class="{ disabled: !item.replyInputText?.trim() || sendingComment }"
                      @click.stop="sendReply(item, comment)"
                    >
                      <text>发送</text>
                    </view>
                    <text class="reply-cancel" @click.stop="cancelReply(item)">取消</text>
                  </view>
                </view>
              </view>

              <!-- 加载更多评论 -->
              <view 
                v-if="item.hasMoreComments && !item.loadingComments"
                class="load-more-comments"
                @click.stop="loadMoreComments(item)"
              >
                <text>加载更多评论</text>
              </view>
              <view v-if="item.loadingComments" class="loading-comments">
                <text>加载中...</text>
              </view>
            </view>
          </view>

          <!-- 收起按钮 -->
          <view 
            v-if="item.commentsExpanded"
            class="collapse-comments"
            @click.stop="collapseComments(item)"
          >
            <text>收起评论</text>
          </view>
        </view>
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
import { ref, onMounted, onUnmounted } from 'vue'
import { onLoad, onShow, onReady } from '@dcloudio/uni-app'
import { useUserStore } from '../../stores/user'
import { contentApi, likeApi, favoriteApi, userApi, commentApi } from '../../api/request'
import { checkLoginAndIntercept } from '../../utils/authGuard'

const userStore = useUserStore()

// 状态
const contentList = ref([])
const searchKeyword = ref('')
const page = ref(1)
const pageSize = ref(15)
const loading = ref(false)
const noMore = ref(false)
const refreshing = ref(false)

// 文本展开/收起相关
const MAX_TEXT_LINES = 5 // 默认显示5行
const MAX_TEXT_LENGTH = 300 // 估算：每行约60字符，5行约300字符

const shouldCollapse = (text) => {
  if (!text) return false
  // 根据字符数估算是否需要折叠
  // 实际显示行数会受到字体大小、容器宽度等因素影响
  return text.length > MAX_TEXT_LENGTH
}

const toggleExpand = (item) => {
  if (!item.hasOwnProperty('isExpanded')) {
    item.isExpanded = false
  }
  item.isExpanded = !item.isExpanded
}

// 图片布局类名
const getImageClass = (total, index) => {
  if (total === 1) return 'single'
  if (total === 2) return 'double'
  if (total === 3) return 'triple'
  if (total === 4) return 'quad'
  if (total >= 5 && total <= 9) return 'grid'
  return 'grid'
}

// 获取图片容器类名
const getImageContainerClass = (total) => {
  if (total === 1) return 'images-single'
  if (total === 2) return 'images-double'
  if (total === 3) return 'images-triple'
  if (total === 4) return 'images-quad'
  if (total >= 5 && total <= 9) return 'images-grid'
  return 'images-grid'
}

// 格式化数字
const formatCount = (count) => {
  if (!count) return '0'
  if (count < 1000) return count.toString()
  if (count < 10000) return (count / 1000).toFixed(1) + 'k'
  return (count / 10000).toFixed(1) + 'w'
}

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

    // 初始化展开状态和评论相关状态
    list.forEach(item => {
      item.isExpanded = false
      item.commentsExpanded = false
      item.commentInputText = ''
      item.showCommentInput = false
      item.replyingTo = null
      item.replyInputText = ''
      item.latestComments = []
      item.hasMoreComments = false
      item.loadingComments = false
    })

    if (reset) {
      contentList.value = list
    } else {
      contentList.value = [...contentList.value, ...list]
    }

    // 批量加载最新评论（懒加载，仅加载前2条）
    const contentIds = list.map(item => item.id)
    if (contentIds.length > 0) {
      // 批量加载最新评论
      Promise.all(contentIds.map(id => loadLatestComments(id))).catch(error => {
        console.warn('批量加载最新评论失败:', error)
      })
      
      // 批量获取评论数量
      try {
        const countResponse = await commentApi.batchGetCommentCount(contentIds)
        const countMap = countResponse.data?.data || {}
        list.forEach(item => {
          item.commentCount = countMap[item.id] || 0
        })
      } catch (error) {
        console.warn('批量获取评论数量失败:', error)
      }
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
      errMsg: error.errMsg,
      response: error.response,
      data: error.data
    })
    
    // 保存错误信息用于显示
    let errorMessage = '加载失败'
    if (error.errMsg) {
      if (error.errMsg.includes('abort') || error.errMsg.includes('fail abort')) {
        errorMessage = '网络连接中断，请检查网络后重试'
      } else if (error.errMsg.includes('timeout')) {
        errorMessage = '请求超时，请稍后重试'
      } else if (error.errMsg.includes('fail')) {
        errorMessage = '网络请求失败，请检查网络连接'
      } else {
        errorMessage = error.errMsg
      }
    } else if (error.message) {
      errorMessage = error.message
    }
    
    errorMsg.value = errorMessage
    
    // 对于网络错误，显示友好的提示
    if (error.statusCode === -1 || (error.errMsg && error.errMsg.includes('abort'))) {
      uni.showModal({
        title: '网络错误',
        content: '无法连接到服务器，请检查：\n1. 网络连接是否正常\n2. 服务器是否运行\n3. IP地址是否正确',
        showCancel: false,
        confirmText: '知道了'
      })
    } else {
      uni.showToast({
        title: errorMessage.length > 20 ? '加载失败' : errorMessage,
        icon: 'none',
        duration: 3000
      })
    }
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

// 点赞（乐观更新）
const handleLike = async (item) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleLike(item)
  })
  if (!canProceed) return

  // 乐观更新：立即更新UI
  const wasLiked = item.isLiked
  const oldLikeCount = item.likeCount || 0
  
  item.isLiked = !wasLiked
  item.likeCount = wasLiked 
    ? Math.max(0, oldLikeCount - 1)
    : oldLikeCount + 1

  try {
    // 发送请求到后端
    if (wasLiked) {
      await likeApi.unlikeContent(item.id)
    } else {
      await likeApi.likeContent(item.id)
    }
    // 请求成功，UI已经更新，无需额外操作
  } catch (error) {
    console.error('点赞失败:', error)
    // 回滚乐观更新
    item.isLiked = wasLiked
    item.likeCount = oldLikeCount
    
    uni.showToast({
      title: '操作失败，请重试',
      icon: 'none'
    })
  }
}

// 收藏（乐观更新）
const handleFavorite = async (item) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('favorite', () => {
    handleFavorite(item)
  })
  if (!canProceed) return

  // 乐观更新：立即更新UI
  const wasFavorited = item.isFavorited
  const oldFavoriteCount = item.favoriteCount || 0
  
  item.isFavorited = !wasFavorited
  item.favoriteCount = wasFavorited 
    ? Math.max(0, oldFavoriteCount - 1)
    : oldFavoriteCount + 1

  try {
    // 发送请求到后端
    if (wasFavorited) {
      await favoriteApi.unfavoriteContent(item.id)
    } else {
      await favoriteApi.favoriteContent(item.id)
    }
    // 请求成功，UI已经更新，无需额外操作
  } catch (error) {
    console.error('收藏失败:', error)
    // 回滚乐观更新
    item.isFavorited = wasFavorited
    item.favoriteCount = oldFavoriteCount
    
    uni.showToast({
      title: '操作失败，请重试',
      icon: 'none'
    })
  }
}

// 评论相关状态
const sendingComment = ref(false)
const commentLists = ref(new Map()) // 存储每个内容的评论列表（完整列表）
const commentPages = ref(new Map()) // 存储每个内容的评论页码
const initialWindowHeight = ref(0) // 初始窗口高度
const commentInputOffset = ref(0) // 评论输入框偏移量（用于处理输入法）

// 全局唯一的评论输入框管理
const activeCommentInputId = ref(null) // 当前展开的评论输入框对应的内容ID
const commentInputCache = ref(new Map()) // 评论输入内容缓存（用于被动关闭时保留内容）

// 展开评论
const expandComments = async (item) => {
  // 检查登录状态（查看评论不需要登录，但发表评论需要）
  if (!userStore.isLoggedIn) {
    // 未登录也可以查看评论，但不能发表
    item.commentsExpanded = true
    item.showCommentInput = false
    await loadComments(item.id, 1)
    return
  }
  
  item.commentsExpanded = true
  
  // 如果还没有加载完整评论列表，则加载
  if (!commentLists.value.has(item.id) || commentLists.value.get(item.id).length === 0) {
    await loadComments(item.id, 1)
  }
  
  // 滚动到评论区域
  setTimeout(() => {
    const query = uni.createSelectorQuery()
    query.select(`.comment-preview-section`).boundingClientRect((data) => {
      if (data) {
        uni.pageScrollTo({
          scrollTop: data.top - 100,
          duration: 300
        })
      }
    }).exec()
  }, 100)
}

// 收起评论
// @param isActiveClose 是否为主动关闭（true=主动关闭，false=被动关闭）
const collapseComments = (item, isActiveClose = false) => {
  if (isActiveClose) {
    // 主动关闭：清空输入内容和缓存
    item.commentInputText = ''
    commentInputCache.value.delete(item.id)
    item.showCommentInput = false
    activeCommentInputId.value = null
  } else {
    // 被动关闭：保存输入内容到缓存
    if (item.commentInputText?.trim()) {
      commentInputCache.value.set(item.id, item.commentInputText)
    }
    item.showCommentInput = false
    activeCommentInputId.value = null
  }
  
  // 收起评论列表（可选，根据需求决定是否收起）
  // item.commentsExpanded = false
  item.replyingTo = null
  item.replyInputText = ''
}

// 点击评论按钮 - 展开/收起评论
const handleComment = async (item) => {
  // 如果当前内容已经有输入框展开，则收起
  if (activeCommentInputId.value === item.id) {
    collapseComments(item, true) // 主动关闭
    return
  }
  
  // 如果其他内容有输入框展开，先关闭它（被动关闭，保留内容）
  if (activeCommentInputId.value !== null && activeCommentInputId.value !== item.id) {
    const previousItem = contentList.value.find(c => c.id === activeCommentInputId.value)
    if (previousItem) {
      // 被动关闭：保存输入内容到缓存
      if (previousItem.commentInputText?.trim()) {
        commentInputCache.value.set(previousItem.id, previousItem.commentInputText)
      }
      // 隐藏输入框但保留评论列表展开状态
      previousItem.showCommentInput = false
    }
  }
  
  // 展开当前内容的评论
  await expandComments(item)
  
  // 恢复缓存的输入内容（如果有）
  if (commentInputCache.value.has(item.id)) {
    item.commentInputText = commentInputCache.value.get(item.id)
  } else {
    item.commentInputText = ''
  }
  
  // 设置当前激活的输入框
  activeCommentInputId.value = item.id
  item.showCommentInput = true
}

// 加载评论列表（完整列表，分页）
const loadComments = async (contentId, page = 1) => {
  try {
    const response = await commentApi.getComments(contentId, page, 10)
    const data = response.data?.data || response.data
    const pageData = data?.records || data?.list || (Array.isArray(data) ? data : [])
    const total = data?.total || pageData.length
    const currentPage = data?.current || page
    
    const existingComments = commentLists.value.get(contentId) || []
    
    if (page === 1) {
      // 第一页，替换
      commentLists.value.set(contentId, pageData)
    } else {
      // 后续页，追加
      commentLists.value.set(contentId, [...existingComments, ...pageData])
    }
    
    // 更新页码和是否有更多
    const contentItem = contentList.value.find(item => item.id === contentId)
    if (contentItem) {
      commentPages.value.set(contentId, currentPage)
      contentItem.hasMoreComments = commentLists.value.get(contentId).length < total
      contentItem.loadingComments = false
    }
  } catch (error) {
    console.error('加载评论失败:', error)
    const contentItem = contentList.value.find(item => item.id === contentId)
    if (contentItem) {
      contentItem.loadingComments = false
    }
  }
}

// 加载热点评论（用于首页预览）
const loadLatestComments = async (contentId) => {
  try {
    // 使用热点评论接口替代最新评论
    const response = await commentApi.getHotComments(contentId, 2)
    const data = response.data?.data || response.data
    const hotComments = Array.isArray(data) ? data : []
    
    const contentItem = contentList.value.find(item => item.id === contentId)
    if (contentItem) {
      contentItem.latestComments = hotComments
      
      // 批量检查点赞状态
      if (userStore.isLoggedIn && hotComments.length > 0) {
        const commentIds = hotComments.map(c => c.id)
        try {
          const likedResponse = await commentApi.batchCheckLiked(commentIds)
          const likedMap = likedResponse.data?.data || {}
          hotComments.forEach(comment => {
            comment.isLiked = !!likedMap[comment.id]
          })
        } catch (error) {
          console.warn('检查评论点赞状态失败:', error)
        }
      }
    }
  } catch (error) {
    console.error('加载热点评论失败:', error)
  }
}

// 加载更多评论
const loadMoreComments = async (item) => {
  if (item.loadingComments) return
  
  item.loadingComments = true
  const currentPage = commentPages.value.get(item.id) || 1
  await loadComments(item.id, currentPage + 1)
}

// 发送评论
const sendComment = async (item) => {
  const text = item.commentInputText?.trim()
  if (!text || !item.id) return
  
  // 检查登录状态
  const canProceed = await checkLoginAndIntercept('comment', () => {
    sendComment(item)
  })
  if (!canProceed) return
  
  sendingComment.value = true
  
  // 乐观更新：立即添加到列表顶部
  const optimisticComment = {
    id: `temp_${Date.now()}`,
    userId: userStore.user.id,
    text: text,
    likeCount: 0,
    isLiked: false,
    createTime: Date.now(),
    parentId: null
  }
  
  const existingComments = commentLists.value.get(item.id) || []
  commentLists.value.set(item.id, [optimisticComment, ...existingComments])
  
  try {
    const response = await commentApi.addComment(item.id, text, null)
    const newComment = response.data?.data || response.data
    
    // 替换临时评论为真实评论
    const comments = commentLists.value.get(item.id) || []
    const index = comments.findIndex(c => c.id === optimisticComment.id)
    if (index >= 0) {
      comments[index] = {
        ...newComment,
        isLiked: false
      }
      commentLists.value.set(item.id, comments)
    } else {
      // 如果找不到，添加到顶部
      commentLists.value.set(item.id, [newComment, ...comments.filter(c => c.id !== optimisticComment.id)])
    }
    
    // 更新评论数
    item.commentCount = (item.commentCount || 0) + 1
    
    // 主动关闭：清空输入内容和缓存
    item.commentInputText = ''
    commentInputCache.value.delete(item.id)
    item.showCommentInput = false
    activeCommentInputId.value = null
    
    uni.showToast({
      title: '评论成功',
      icon: 'success'
    })
  } catch (error) {
    console.error('发送评论失败:', error)
    // 回滚乐观更新
    const comments = commentLists.value.get(item.id) || []
    commentLists.value.set(item.id, comments.filter(c => c.id !== optimisticComment.id))
    
    uni.showToast({
      title: error.message || '评论失败',
      icon: 'none'
    })
  } finally {
    sendingComment.value = false
  }
}

// 取消评论
const cancelComment = (item) => {
  // 主动关闭：清空输入内容和缓存
  item.commentInputText = ''
  commentInputCache.value.delete(item.id)
  item.showCommentInput = false
  activeCommentInputId.value = null
}

// 显示回复输入框
const showReplyInput = async (item, comment) => {
  const canProceed = await checkLoginAndIntercept('comment', () => {
    showReplyInput(item, comment)
  })
  if (!canProceed) return
  
  item.replyingTo = comment.id
  item.replyInputText = ''
  
  // 确保评论区域展开
  if (!item.commentsExpanded) {
    await expandComments(item)
  }
}

// 发送回复
const sendReply = async (item, parentComment) => {
  const text = item.replyInputText?.trim()
  if (!text || !item.id || !parentComment.id) return
  
  sendingComment.value = true
  
  // 乐观更新
  const optimisticReply = {
    id: `temp_${Date.now()}`,
    userId: userStore.user.id,
    text: text,
    likeCount: 0,
    isLiked: false,
    createTime: Date.now(),
    parentId: parentComment.id
  }
  
  try {
    const response = await commentApi.addComment(item.id, text, parentComment.id)
    const newReply = response.data?.data || response.data
    
    // 添加到评论列表（回复显示在父评论下方）
    const comments = commentLists.value.get(item.id) || []
    const parentIndex = comments.findIndex(c => c.id === parentComment.id)
    if (parentIndex >= 0) {
      // 在父评论后插入回复
      comments.splice(parentIndex + 1, 0, {
        ...newReply,
        isLiked: false
      })
      commentLists.value.set(item.id, comments)
    }
    
    // 更新评论数
    item.commentCount = (item.commentCount || 0) + 1
    item.replyingTo = null
    item.replyInputText = ''
    
    uni.showToast({
      title: '回复成功',
      icon: 'success'
    })
  } catch (error) {
    console.error('发送回复失败:', error)
    uni.showToast({
      title: error.message || '回复失败',
      icon: 'none'
    })
  } finally {
    sendingComment.value = false
  }
}

// 取消回复
const cancelReply = (item) => {
  item.replyingTo = null
  item.replyInputText = ''
}

// 评论输入框聚焦
const handleCommentInputFocus = (item) => {
  // 监听窗口高度变化（处理输入法唤起）
  handleWindowResize()
  
  // 滚动到输入框位置，确保输入框可见
  setTimeout(() => {
    const query = uni.createSelectorQuery()
    query.select(`.comment-input-inline`).boundingClientRect((data) => {
      if (data) {
        // 获取可视区域高度
        const systemInfo = uni.getSystemInfoSync()
        const viewportHeight = systemInfo.windowHeight
        
        // 计算输入框距离视口顶部的距离
        const inputTop = data.top
        const inputBottom = data.bottom
        
        // 如果输入框在可视区域外或接近边缘，则滚动
        if (inputTop < 100 || inputBottom > viewportHeight - 200) {
          uni.pageScrollTo({
            scrollTop: data.top - 200,
            duration: 300
          })
        }
      }
    }).exec()
  }, 300)
}

// 评论输入框失焦
const handleCommentInputBlur = () => {
  // 延迟恢复，给点击发送按钮的时间
  setTimeout(() => {
    commentInputOffset.value = 0
  }, 200)
}

// 回复输入框聚焦
const handleReplyInputFocus = (item) => {
  // 监听窗口高度变化（处理输入法唤起）
  handleWindowResize()
  
  setTimeout(() => {
    const query = uni.createSelectorQuery()
    query.select(`.reply-input-inline`).boundingClientRect((data) => {
      if (data) {
        uni.pageScrollTo({
          scrollTop: data.top - 200,
          duration: 300
        })
      }
    }).exec()
  }, 300)
}

// 回复输入框失焦
const handleReplyInputBlur = () => {
  // 延迟恢复
  setTimeout(() => {
    commentInputOffset.value = 0
  }, 200)
}

// 监听窗口高度变化（处理输入法唤起）
const handleWindowResize = () => {
  const systemInfo = uni.getSystemInfoSync()
  const currentHeight = systemInfo.windowHeight
  
  if (initialWindowHeight.value === 0) {
    initialWindowHeight.value = currentHeight
    return
  }
  
  // 高度变小说明输入法唤起
  if (currentHeight < initialWindowHeight.value - 50) {
    commentInputOffset.value = -(initialWindowHeight.value - currentHeight)
  } else {
    // 高度恢复，关闭输入法
    commentInputOffset.value = 0
  }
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


// 评论点赞
const handleCommentLike = async (comment, contentId) => {
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleCommentLike(comment, contentId)
  })
  if (!canProceed) return
  
  // 乐观更新
  const wasLiked = comment.isLiked
  comment.isLiked = !wasLiked
  comment.likeCount = wasLiked 
    ? Math.max(0, (comment.likeCount || 0) - 1)
    : (comment.likeCount || 0) + 1
  
  try {
    if (wasLiked) {
      await commentApi.unlikeComment(comment.id)
    } else {
      await commentApi.likeComment(comment.id)
    }
  } catch (error) {
    console.error('评论点赞失败:', error)
    // 回滚乐观更新
    comment.isLiked = wasLiked
    comment.likeCount = wasLiked 
      ? (comment.likeCount || 0) + 1
      : Math.max(0, (comment.likeCount || 0) - 1)
    
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

// 初始化窗口高度监听
onMounted(() => {
  const systemInfo = uni.getSystemInfoSync()
  initialWindowHeight.value = systemInfo.windowHeight
  
  // 监听窗口大小变化
  uni.onWindowResize(handleWindowResize)
})

onUnmounted(() => {
  uni.offWindowResize(handleWindowResize)
})
</script>

<style lang="scss" scoped>
.container {
  background-color: #F5F5F5;
  min-height: 100vh;
  width: 100%;
  padding: 0;
  
  // 桌面端最大宽度768px居中
  // #ifdef H5
  max-width: 768px;
  margin: 0 auto;
  // #endif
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
  padding: 32rpx 32rpx;
  box-sizing: border-box;
  
  // 移动端16px padding
  // #ifdef APP-PLUS || MP
  padding: 32rpx;
  // #endif
  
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
  margin-bottom: 32rpx; // 16-24px间距，这里用32rpx约等于16px
  padding: 32rpx;
  border-radius: 16rpx; // 8-12px圆角，这里用16rpx约等于8px
  box-shadow: 0 2rpx 12rpx rgba(0, 0, 0, 0.08);
  width: 100%;
  box-sizing: border-box;
  transition: all 0.2s ease;
  
  &:active {
    transform: scale(0.98);
    box-shadow: 0 1rpx 6rpx rgba(0, 0, 0, 0.1);
  }
}

// 用户信息区
.user-info-header {
  display: flex;
  align-items: center;
  margin-bottom: 24rpx;
}

.user-avatar {
  width: 64rpx; // 32-40px，这里用64rpx约等于32px
  height: 64rpx;
  border-radius: 50%;
  margin-right: 16rpx; // 8-12px间距
  flex-shrink: 0;
  cursor: pointer;
  transition: transform 0.2s ease;
  
  &:active {
    transform: scale(0.95);
  }
}

.user-meta {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.user-name {
  font-size: 32rpx; // 16px
  font-weight: 600;
  color: #333333;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

.publish-time {
  font-size: 24rpx; // 12-14px
  color: #999999;
}

// 内容主体区
.content-body {
  margin-bottom: 24rpx;
  cursor: pointer;
}

.content-title {
  display: block;
  font-size: 36rpx; // 18-20px
  font-weight: 600;
  line-height: 1.4;
  color: #1a1a1a;
  margin-bottom: 16rpx;
}

.content-text-wrapper {
  position: relative;
}

.content-text {
  display: block;
  font-size: 32rpx; // 16px
  line-height: 1.7; // 1.6-1.8
  color: #333333;
  word-break: break-word;
  white-space: pre-wrap;
  
  &.text-collapsed {
    display: -webkit-box;
    -webkit-line-clamp: 5; // 默认5行
    line-clamp: 5; // 标准属性
    -webkit-box-orient: vertical;
    overflow: hidden;
    text-overflow: ellipsis;
  }
}

.expand-toggle {
  display: inline-block;
  font-size: 28rpx;
  color: #2563eb;
  margin-top: 8rpx;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

// 图片网格布局
.content-images-grid {
  display: grid;
  gap: 12rpx; // 6px间距
  margin-top: 16rpx;
  
  // 单张图片布局
  &.images-single {
    grid-template-columns: 1fr;
    
    .image-item {
      width: 100%;
      aspect-ratio: 16 / 9;
    }
  }
  
  // 两张图片布局
  &.images-double {
    grid-template-columns: repeat(2, 1fr);
    
    .image-item {
      aspect-ratio: 1;
    }
  }
  
  // 三张图片布局
  &.images-triple {
    grid-template-columns: repeat(3, 1fr);
    
    .image-item {
      aspect-ratio: 1;
    }
  }
  
  // 四张图片布局
  &.images-quad {
    grid-template-columns: repeat(2, 1fr);
    
    .image-item {
      aspect-ratio: 1;
    }
  }
  
  // 5-9张图片网格布局
  &.images-grid {
    grid-template-columns: repeat(3, 1fr);
    
    .image-item {
      aspect-ratio: 1;
    }
  }
}

.image-item {
  position: relative;
  overflow: hidden;
  border-radius: 12rpx; // 6px圆角
  cursor: pointer;
  transition: transform 0.2s ease;
  
  &:active {
    transform: scale(0.98);
  }
}

.content-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.image-more {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #ffffff;
  font-size: 32rpx;
  font-weight: 600;
}

// 互动操作区
.action-bar {
  display: flex;
  align-items: center;
  padding-top: 20rpx;
  border-top: 1rpx solid #f0f0f0;
  gap: 32rpx;
}

.action-item {
  display: flex;
  align-items: center;
  gap: 8rpx;
  padding: 8rpx 12rpx;
  border-radius: 8rpx;
  cursor: pointer;
  transition: all 0.2s ease;
  
  &:active {
    background-color: #f5f5f5;
    transform: scale(0.95);
  }
  
  &.active {
    .action-icon {
      opacity: 1;
    }
    
    .action-count {
      color: #2563eb;
      font-weight: 600;
    }
  }
}

.action-icon {
  font-size: 32rpx;
  opacity: 0.7;
  transition: all 0.2s ease;
}

.action-item.active .action-icon {
  opacity: 1;
}

// 已点赞状态颜色
.action-like.active .action-icon {
  filter: hue-rotate(200deg) saturate(1.5);
}

// 已收藏状态颜色
.action-favorite.active .action-icon {
  filter: hue-rotate(40deg) saturate(1.5);
}

.action-count {
  font-size: 26rpx;
  color: #666666;
  transition: color 0.2s ease;
}

.action-share {
  margin-left: auto;
}

.loading-more,
.no-more {
  text-align: center;
  padding: 40rpx;
  color: #999;
  font-size: 24rpx;
}

// 评论预览区域
.comment-preview-section {
  margin-top: 24rpx;
  padding-top: 24rpx;
  border-top: 1rpx solid #f0f0f0;
}

.comment-count-hint {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16rpx;
}

.comment-count-text {
  font-size: 28rpx; // 14px
  color: #999999;
}

.view-all-comments {
  font-size: 28rpx;
  color: #2563eb;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

.no-comments-hint {
  font-size: 28rpx;
  color: #999999;
  display: block;
  margin-bottom: 16rpx;
}

// 最新评论预览
.latest-comments-preview {
  margin-top: 12rpx;
}

.comment-preview-item {
  display: flex;
  margin-bottom: 12rpx;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

.comment-preview-author {
  font-size: 28rpx;
  color: #666666;
  font-weight: 600;
  margin-right: 8rpx;
}

.comment-preview-text {
  font-size: 28rpx;
  color: #999999;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

// 展开的评论区域
.comments-expanded {
  margin-top: 16rpx;
}

// 评论输入框容器（带展开动画）
.comment-input-wrapper {
  max-height: 0;
  overflow: hidden;
  transition: max-height 0.3s ease-in-out, opacity 0.3s ease-in-out;
  opacity: 0;
  
  &.expanded {
    max-height: 200rpx;
    opacity: 1;
  }
}

// 内联评论输入框
.comment-input-inline {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 16rpx 0;
  margin-bottom: 16rpx;
  border-bottom: 1rpx solid #f0f0f0;
  transition: transform 0.3s ease;
}

.comment-input-avatar {
  width: 56rpx; // 28px
  height: 56rpx;
  border-radius: 50%;
  flex-shrink: 0;
}

.comment-input-field {
  flex: 1;
  height: 64rpx;
  background-color: #f5f5f5;
  border-radius: 32rpx;
  padding: 0 24rpx;
  font-size: 28rpx;
  color: #333333;
}

.comment-send-inline {
  padding: 12rpx 24rpx;
  background-color: #2563eb;
  border-radius: 32rpx;
  color: #ffffff;
  font-size: 26rpx;
  cursor: pointer;
  transition: all 0.2s ease;
  white-space: nowrap;
  
  &:active {
    background-color: #1d4ed8;
    transform: scale(0.95);
  }
  
  &.disabled {
    background-color: #cccccc;
    cursor: not-allowed;
  }
}

.comment-cancel-inline {
  padding: 12rpx 24rpx;
  color: #666666;
  font-size: 26rpx;
  cursor: pointer;
  white-space: nowrap;
  transition: opacity 0.2s ease;
  
  &:active {
    opacity: 0.7;
  }
}

// 评论列表
.comments-list {
  margin-top: 16rpx;
}

.comment-item-inline {
  display: flex;
  margin-bottom: 24rpx; // 12px间距
  gap: 12rpx;
  
  &:last-child {
    margin-bottom: 0;
  }
}

.comment-avatar-inline {
  width: 56rpx; // 28px
  height: 56rpx;
  border-radius: 50%;
  flex-shrink: 0;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

.comment-content-inline {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.comment-header-inline {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 8rpx;
}

.comment-author-inline {
  font-size: 28rpx;
  font-weight: 600;
  color: #333333;
}

.comment-time-inline {
  font-size: 24rpx;
  color: #999999;
}

.comment-text-inline {
  font-size: 28rpx;
  line-height: 1.6;
  color: #666666;
  margin-bottom: 12rpx;
  word-break: break-word;
  white-space: pre-wrap;
}

.comment-actions-inline {
  display: flex;
  align-items: center;
  gap: 24rpx;
}

.comment-action-btn {
  display: flex;
  align-items: center;
  gap: 8rpx;
  cursor: pointer;
  transition: all 0.2s ease;
  
  &:active {
    opacity: 0.7;
  }
  
  &.active {
    .action-icon-small {
      opacity: 1;
    }
    .action-count-small {
      color: #2563eb;
      font-weight: 600;
    }
  }
}

.action-icon-small {
  font-size: 24rpx;
  opacity: 0.7;
}

.action-count-small {
  font-size: 24rpx;
  color: #666666;
}

.action-text-small {
  font-size: 24rpx;
  color: #666666;
}

// 回复输入框
.reply-input-inline {
  margin-top: 12rpx;
  padding: 12rpx;
  background-color: #f8f8f8;
  border-radius: 8rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  flex-wrap: wrap;
}

.reply-prefix {
  font-size: 26rpx;
  color: #2563eb;
  font-weight: 600;
}

.reply-input-field {
  flex: 1;
  min-width: 200rpx;
  height: 56rpx;
  background-color: #ffffff;
  border-radius: 28rpx;
  padding: 0 20rpx;
  font-size: 26rpx;
  color: #333333;
}

.reply-send-btn {
  padding: 10rpx 20rpx;
  background-color: #2563eb;
  border-radius: 28rpx;
  color: #ffffff;
  font-size: 24rpx;
  cursor: pointer;
  
  &:active {
    background-color: #1d4ed8;
  }
  
  &.disabled {
    background-color: #cccccc;
    cursor: not-allowed;
  }
}

.reply-cancel {
  font-size: 24rpx;
  color: #999999;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

// 加载更多评论
.load-more-comments {
  text-align: center;
  padding: 20rpx;
  color: #2563eb;
  font-size: 26rpx;
  cursor: pointer;
  
  &:active {
    opacity: 0.7;
  }
}

.loading-comments {
  text-align: center;
  padding: 20rpx;
  color: #999999;
  font-size: 26rpx;
}

// 收起评论
.collapse-comments {
  text-align: center;
  padding: 16rpx;
  color: #2563eb;
  font-size: 26rpx;
  cursor: pointer;
  margin-top: 16rpx;
  
  &:active {
    opacity: 0.7;
  }
}

</style>


