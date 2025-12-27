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

            <!-- 评论列表（两级视觉层级） -->
            <view class="comments-list">
              <view 
                v-for="comment in (commentLists.get(item.id) || [])"
              v-long-press="{ onLongPress: () => handleLongPress(comment), onCancel: () => (comment.pressing = false) }" 
                :key="comment.id"
                class="comment-item-inline"
              >
                <!-- 一级评论 -->
                <view class="comment-main-inline">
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
                      <!-- 删除按钮（仅自己或内容作者可见） -->
                      <view 
                        v-if="userStore.isLoggedIn && (comment.userId === userStore.user?.id || item.userId === userStore.user?.id)"
                        class="comment-action-btn"
                        @click.stop="deleteComment(item, comment)"
                      >
                        <text class="action-icon-small">🗑️</text>
                        <text class="action-text-small">删除</text>
                      </view>
                    </view>
                  </view>
                </view>

                <!-- 子评论（两级视觉层级，扁平化展示） -->
                <view v-if="comment.visibleReplies && comment.visibleReplies.length > 0" class="replies-list-inline">
                  <view 
                    v-for="reply in comment.visibleReplies" 
                    :key="reply.id"
                    class="reply-item-inline"
                    :class="{ 'reply-level-2': reply.level === 2, 'reply-level-3plus': reply.level > 2 }"
                  >
                    <image 
                      class="reply-avatar-inline" 
                      :src="getUserAvatar(reply.userId)" 
                      mode="aspectFill"
                      @click.stop="goToUserProfile(reply.userId)"
                    />
                    <view class="reply-content-inline">
                      <view class="reply-header-inline">
                        <text class="reply-author-inline">{{ getUserName(reply.userId) }}</text>
                        <text class="reply-time-inline">{{ formatTime(reply.createTime) }}</text>
                      </view>
                      <text class="reply-text-inline">
                        <text v-if="reply.level > 2 && reply.quotedUserName" class="reply-quoted-user">
                          @{{ reply.quotedUserName }}
                        </text>
                        {{ reply.text }}
                      </text>
                      <view class="reply-actions-inline">
                        <view 
                          class="comment-action-btn"
                          :class="{ 'active': reply.isLiked }"
                          @click.stop="handleReplyLike(reply, item.id)"
                        >
                          <text class="action-icon-small">👍</text>
                          <text class="action-count-small">{{ reply.likeCount || 0 }}</text>
                        </view>
                        <view 
                          class="comment-action-btn"
                          @click.stop="showReplyInput(item, reply)"
                        >
                          <text class="action-icon-small">💬</text>
                          <text class="action-text-small">回复</text>
                        </view>
                        <!-- 删除按钮（仅自己或内容作者可见） -->
                        <view 
                          v-if="userStore.isLoggedIn && (reply.userId === userStore.user?.id || item.userId === userStore.user?.id)"
                          class="comment-action-btn"
                          @click.stop="deleteComment(item, reply)"
                        >
                          <text class="action-icon-small">🗑️</text>
                          <text class="action-text-small">删除</text>
                        </view>
                      </view>
                    </view>
                  </view>
                  
                  <!-- 查看更多回复（仅当有超过3条子评论时显示） -->
                  <view 
                    v-if="comment.hasMoreReplies"
                    class="view-more-replies-inline"
                    @click.stop="loadMoreReplies(item, comment)"
                  >
                    <view v-if="comment.loadingReplies" class="loading-replies-icon">
                      <text class="loading-icon">⟳</text>
                    </view>
                    <text>{{ comment.loadingReplies ? '加载中...' : `查看更多回复 (${comment.replyCount - comment.visibleReplies.length})` }}</text>
                  </view>
                </view>

                <!-- 回复输入框（统一在评论底部） -->
                <view v-if="item.replyingTo && (item.replyingTo === comment.id || (comment.allReplies && comment.allReplies.some(r => r.id === item.replyingTo)))" class="reply-input-inline">
                  <text class="reply-prefix">@{{ item.replyingTo === comment.id ? getUserName(comment.userId) : getUserName(commentMap.value.get(item.replyingTo)?.userId) }}</text>
                  <input 
                    class="reply-input-field" 
                    v-model="item.replyInputText"
                    placeholder="写下你的回复..."
                    maxlength="500"
                    @focus="handleReplyInputFocus(item)"
                    @blur="handleReplyInputBlur"
                    @confirm="sendReply(item, item.replyingTo === comment.id ? comment : commentMap.value.get(item.replyingTo))"
                  />
                  <view 
                    class="reply-send-btn" 
                    :class="{ disabled: !item.replyInputText?.trim() || sendingComment }"
                    @click.stop="sendReply(item, item.replyingTo === comment.id ? comment : commentMap.value.get(item.replyingTo))"
                  >
                    <text>发送</text>
                  </view>
                  <text class="reply-cancel" @click.stop="cancelReply(item)">取消</text>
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

// 互动数据缓存（分离存储）
const interactionMap = ref(new Map()) // contentId -> { likeCount, commentCount, favoriteCount, isLiked, isFavorited }

// 加载内容（解耦：先加载内容主体，再并行加载互动数据）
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
    // 1. 先加载内容主体（不包含互动统计）
    const response = await contentApi.getContentList(page.value, pageSize.value)
    console.log('收到响应:', response)
    
    // 处理多种数据格式
    let data = response.data
    if (data && typeof data === 'object' && !Array.isArray(data)) {
      data = data.data || data
    }
    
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
      // 初始化长按删除相关状态
      item.showDeleteBtn = false
      item.pressing = false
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

// 点赞（乐观更新，操作由当前UI状态决定）
const handleLike = async (item) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleLike(item)
  })
  if (!canProceed) return

  // 根据当前UI状态决定操作（状态驱动，而非点击意图）
  const currentIsLiked = item.isLiked || false
  const action = currentIsLiked ? 'unlike' : 'like'
  const oldLikeCount = item.likeCount || 0
  
  // 乐观更新：立即更新UI和缓存
  item.isLiked = !currentIsLiked
  item.likeCount = currentIsLiked 
    ? Math.max(0, oldLikeCount - 1)
    : oldLikeCount + 1
  
  // 更新互动数据缓存
  const stats = interactionMap.value.get(item.id) || {}
  interactionMap.value.set(item.id, {
    ...stats,
    isLiked: !currentIsLiked,
    likeCount: item.likeCount
  })

  try {
    // 使用统一互动接口（如果可用）或现有接口
    try {
      const response = await contentApi.interact(item.id, action)
      // 如果成功，用后端返回值校准
      if (response.data) {
        const newStats = response.data.data || response.data
        if (newStats.likeCount !== undefined) {
          item.likeCount = newStats.likeCount
          const cachedStats = interactionMap.value.get(item.id) || {}
          interactionMap.value.set(item.id, {
            ...cachedStats,
            likeCount: newStats.likeCount,
            isLiked: newStats.hasLiked !== undefined ? newStats.hasLiked : item.isLiked
          })
        }
      }
    } catch (apiError) {
      // 如果统一接口不可用，使用现有接口
      if (currentIsLiked) {
        await likeApi.unlikeContent(item.id)
      } else {
        await likeApi.likeContent(item.id)
      }
    }
  } catch (error) {
    console.error('点赞失败:', error)
    
    // 智能回滚：根据错误类型处理
    const statusCode = error.response?.status || error.statusCode
    
    if (statusCode === 409) {
      // 409 冲突：同步最新真实状态
      try {
        const statusResponse = await contentApi.batchCheckStatus([item.id])
        const statusData = statusResponse.data?.data || statusResponse.data || {}
        const latestStatus = statusData[item.id] || {}
        
        item.isLiked = latestStatus.isLiked || false
        item.likeCount = latestStatus.likeCount || item.likeCount
        interactionMap.value.set(item.id, {
          likeCount: latestStatus.likeCount || item.likeCount,
          commentCount: item.commentCount || 0,
          favoriteCount: item.favoriteCount || 0,
          isLiked: latestStatus.isLiked || false,
          isFavorited: item.isFavorited || false
        })
      } catch (refreshError) {
        console.error('刷新状态失败:', refreshError)
        // 如果刷新也失败，回滚UI
        item.isLiked = currentIsLiked
        item.likeCount = oldLikeCount
      }
    } else if (statusCode >= 500 || !statusCode) {
      // 5xx 或网络错误：回滚UI
      item.isLiked = currentIsLiked
      item.likeCount = oldLikeCount
      const cachedStats = interactionMap.value.get(item.id) || {}
      interactionMap.value.set(item.id, {
        ...cachedStats,
        isLiked: currentIsLiked,
        likeCount: oldLikeCount
      })
      
      uni.showToast({
        title: '操作失败，请重试',
        icon: 'none'
      })
    } else {
      // 其他错误：回滚UI
      item.isLiked = currentIsLiked
      item.likeCount = oldLikeCount
      uni.showToast({
        title: error.message || '操作失败',
        icon: 'none'
      })
    }
  }
}

// 收藏（乐观更新 + 智能回滚，操作由当前UI状态决定）
const handleFavorite = async (item) => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('favorite', () => {
    handleFavorite(item)
  })
  if (!canProceed) return

  // 根据当前UI状态决定操作（状态驱动，而非点击意图）
  const currentIsFavorited = item.isFavorited || false
  const action = currentIsFavorited ? 'unfavorite' : 'favorite'
  const oldFavoriteCount = item.favoriteCount || 0
  
  // 乐观更新：立即更新UI和缓存
  item.isFavorited = !currentIsFavorited
  item.favoriteCount = currentIsFavorited 
    ? Math.max(0, oldFavoriteCount - 1)
    : oldFavoriteCount + 1
  
  // 更新互动数据缓存
  const stats = interactionMap.value.get(item.id) || {}
  interactionMap.value.set(item.id, {
    ...stats,
    isFavorited: !currentIsFavorited,
    favoriteCount: item.favoriteCount
  })

  try {
    // 使用统一互动接口（如果可用）或现有接口
    try {
      const response = await contentApi.interact(item.id, action)
      // 如果成功，用后端返回值校准
      if (response.data) {
        const newStats = response.data.data || response.data
        if (newStats.favoriteCount !== undefined) {
          item.favoriteCount = newStats.favoriteCount
          const cachedStats = interactionMap.value.get(item.id) || {}
          interactionMap.value.set(item.id, {
            ...cachedStats,
            favoriteCount: newStats.favoriteCount,
            isFavorited: newStats.hasFavorited !== undefined ? newStats.hasFavorited : item.isFavorited
          })
        }
      }
    } catch (apiError) {
      // 如果统一接口不可用，使用现有接口
      if (currentIsFavorited) {
        await favoriteApi.unfavoriteContent(item.id)
      } else {
        await favoriteApi.favoriteContent(item.id)
      }
    }
  } catch (error) {
    console.error('收藏失败:', error)
    
    // 智能回滚：根据错误类型处理
    const statusCode = error.response?.status || error.statusCode
    
    if (statusCode === 409) {
      // 409 冲突：同步最新真实状态
      try {
        const statusResponse = await contentApi.batchCheckStatus([item.id])
        const statusData = statusResponse.data?.data || statusResponse.data || {}
        const latestStatus = statusData[item.id] || {}
        
        item.isFavorited = latestStatus.isFavorited || false
        item.favoriteCount = latestStatus.favoriteCount || item.favoriteCount
        interactionMap.value.set(item.id, {
          likeCount: item.likeCount || 0,
          commentCount: item.commentCount || 0,
          favoriteCount: latestStatus.favoriteCount || item.favoriteCount,
          isLiked: item.isLiked || false,
          isFavorited: latestStatus.isFavorited || false
        })
      } catch (refreshError) {
        console.error('刷新状态失败:', refreshError)
        item.isFavorited = currentIsFavorited
        item.favoriteCount = oldFavoriteCount
      }
    } else if (statusCode >= 500 || !statusCode) {
      // 5xx 或网络错误：回滚UI
      item.isFavorited = currentIsFavorited
      item.favoriteCount = oldFavoriteCount
      const cachedStats = interactionMap.value.get(item.id) || {}
      interactionMap.value.set(item.id, {
        ...cachedStats,
        isFavorited: currentIsFavorited,
        favoriteCount: oldFavoriteCount
      })
      
      uni.showToast({
        title: '操作失败，请重试',
        icon: 'none'
      })
    } else {
      // 其他错误：回滚UI
      item.isFavorited = currentIsFavorited
      item.favoriteCount = oldFavoriteCount
      uni.showToast({
        title: error.message || '操作失败',
        icon: 'none'
      })
    }
  }
}

// 评论相关状态
const sendingComment = ref(false)
const commentLists = ref(new Map()) // 存储每个内容的扁平化评论列表（一级评论+扁平化的子评论）
const commentPages = ref(new Map()) // 存储每个内容的评论页码
const initialWindowHeight = ref(0) // 初始窗口高度
const commentInputOffset = ref(0) // 评论输入框偏移量（用于处理输入法）

// 评论映射表（用于快速查找）
const commentMap = ref(new Map()) // id -> comment
const commentChildrenMap = ref(new Map()) // parentId -> comment[]

// 全局唯一的评论输入框管理
const activeCommentInputId = ref(null) // 当前展开的评论输入框对应的内容ID
const commentInputCache = ref(new Map()) // 评论输入内容缓存（用于被动关闭时保留内容）

// 评论展开状态缓存（用于收起/展开交互）
const commentsExpandedState = ref(new Map()) // contentId -> isCommentsExpanded

// 展开评论（带本地缓存优化）
const expandComments = async (item) => {
  // 设置展开状态
  item.commentsExpanded = true
  commentsExpandedState.value.set(item.id, true)
  
  // 检查本地缓存是否存在
  const cachedComments = commentLists.value.get(item.id)
  if (cachedComments && cachedComments.length > 0) {
    // 缓存存在，直接使用，不请求后端
    console.log('从缓存加载评论:', item.id, cachedComments.length)
    return
  }
  
  // 缓存不存在，首次加载
  console.log('首次加载评论:', item.id)
  
  // 检查登录状态（查看评论不需要登录，但发表评论需要）
  if (!userStore.isLoggedIn) {
    // 未登录也可以查看评论，但不能发表
    item.showCommentInput = false
    await loadComments(item.id, 1)
    return
  }
  
  await loadComments(item.id, 1)
  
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

// 收起评论（保留缓存，仅隐藏UI）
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
  
  // 设置收起状态（不销毁缓存）
  item.commentsExpanded = false
  commentsExpandedState.value.set(item.id, false)
  
  // 注意：不删除 commentLists.value 中的缓存数据
  // 评论数据保留在内存中，下次展开时直接使用
  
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

// 扁平化评论数据，构建父子关系（类似详情页）
const flattenComments = (allComments, contentId) => {
  // 重置映射表
  const contentCommentMap = new Map()
  const contentCommentChildrenMap = new Map()
  
  // 构建映射表
  allComments.forEach(comment => {
    contentCommentMap.set(comment.id, comment)
    
    if (comment.parentId) {
      if (!contentCommentChildrenMap.has(comment.parentId)) {
        contentCommentChildrenMap.set(comment.parentId, [])
      }
      contentCommentChildrenMap.get(comment.parentId).push(comment)
    }
  })
  
  // 分离一级评论和子评论
  const level1Comments = allComments.filter(c => !c.parentId)
  
  // 为每个一级评论处理子评论
  level1Comments.forEach(comment => {
    comment.visibleReplies = [] // 可见的子评论（最多3条）
    comment.allReplies = [] // 所有子评论（扁平化）
    comment.replyCount = 0 // 子评论总数
    
    // 递归获取所有子评论（扁平化，按嵌套深度优先）
    const getAllChildren = (parentId, level = 1) => {
      const children = contentCommentChildrenMap.get(parentId) || []
      // 按创建时间正序排序（最早在上）
      const sortedChildren = children.sort((a, b) => {
        const timeA = new Date(a.createTime || 0).getTime()
        const timeB = new Date(b.createTime || 0).getTime()
        return timeA - timeB
      })
      
      sortedChildren.forEach(child => {
        // 计算层级和引用用户
        child.level = level
        if (level > 1) {
          // 三级及以上，需要找到被回复的用户
          const parentComment = contentCommentMap.get(child.parentId)
          if (parentComment) {
            child.quotedUserId = parentComment.userId
            child.quotedUserName = getUserName(parentComment.userId)
          }
        }
        comment.allReplies.push(child)
        // 递归获取子评论的子评论（嵌套深度优先）
        getAllChildren(child.id, level + 1)
      })
    }
    
    getAllChildren(comment.id)
    comment.replyCount = comment.allReplies.length
    
    // 默认显示前3条（按时间正序，最早在上）
    comment.visibleReplies = comment.allReplies.slice(0, 3)
    comment.hasMoreReplies = comment.allReplies.length > 3
    comment.loadingReplies = false
  })
  
  // 更新全局映射表
  commentMap.value = new Map([...commentMap.value, ...contentCommentMap])
  commentChildrenMap.value = new Map([...commentChildrenMap.value, ...contentCommentChildrenMap])
  
  return level1Comments
}

// 加载评论列表（完整列表，分页，扁平化处理）
// 第一页仅展示前2条一级评论，后续页正常分页
const loadComments = async (contentId, page = 1) => {
  try {
    // 第一页只加载前2条一级评论
    const pageSize = page === 1 ? 2 : 20
    const response = await commentApi.getComments(contentId, page, pageSize)
    const data = response.data?.data || response.data
    const pageData = data?.records || data?.list || (Array.isArray(data) ? data : [])
    const total = data?.total || pageData.length
    const currentPage = data?.current || page
    
    // 为每个一级评论加载所有子评论（扁平化）
    const allCommentsFlat = []
    for (const comment of pageData) {
      allCommentsFlat.push(comment)
      comment.isLiked = false
      
      // 加载所有子评论（扁平化）
      try {
        const repliesResponse = await commentApi.getRepliesPage(comment.id, 1, 1000) // 获取所有回复
        const repliesData = repliesResponse.data?.data || repliesResponse.data
        const allReplies = repliesData?.records || repliesData?.list || (Array.isArray(repliesData) ? repliesData : [])
        allCommentsFlat.push(...allReplies)
      } catch (error) {
        console.warn('加载子评论失败:', error)
      }
    }
    
    // 扁平化处理
    const flattened = flattenComments(allCommentsFlat, contentId)
    
    const existingComments = commentLists.value.get(contentId) || []
    
    if (page === 1) {
      // 第一页，替换
      commentLists.value.set(contentId, flattened)
    } else {
      // 后续页，追加
      commentLists.value.set(contentId, [...existingComments, ...flattened])
    }
    
    // 检查一级评论点赞状态
    if (userStore.isLoggedIn && flattened.length > 0) {
      const commentIds = flattened.map(c => c.id)
      try {
        const likedResponse = await commentApi.batchCheckLiked(commentIds)
        const likedMap = likedResponse.data?.data || {}
        flattened.forEach(comment => {
          comment.isLiked = !!likedMap[comment.id]
          // 检查子评论点赞状态
          if (comment.allReplies && comment.allReplies.length > 0) {
            const replyIds = comment.allReplies.map(r => r.id)
            commentApi.batchCheckLiked(replyIds).then(replyLikedResponse => {
              const replyLikedMap = replyLikedResponse.data?.data || {}
              comment.allReplies.forEach(reply => {
                reply.isLiked = !!replyLikedMap[reply.id]
              })
            }).catch(err => console.warn('检查子评论点赞状态失败:', err))
          }
        })
      } catch (error) {
        console.warn('检查评论点赞状态失败:', error)
      }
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

// 加载热点评论（用于首页预览，仅展示前2条一级评论）
const loadLatestComments = async (contentId) => {
  try {
    // 使用热点评论接口，只获取前2条一级评论
    const response = await commentApi.getHotComments(contentId, 2)
    const data = response.data?.data || response.data
    const hotComments = Array.isArray(data) ? data : []
    
    const contentItem = contentList.value.find(item => item.id === contentId)
    if (contentItem) {
      // 为每个一级评论加载子评论（最多3条）
      for (const comment of hotComments) {
        comment.visibleReplies = []
        comment.allReplies = []
        comment.replyCount = 0
        
        try {
          // 加载所有子评论
          const repliesResponse = await commentApi.getRepliesPage(comment.id, 1, 1000)
          const repliesData = repliesResponse.data?.data || repliesResponse.data
          const allReplies = repliesData?.records || repliesData?.list || (Array.isArray(repliesData) ? repliesData : [])
          
          // 扁平化处理并排序（按时间正序，嵌套深度优先）
          const allCommentsFlat = [comment, ...allReplies]
          const flattened = flattenComments(allCommentsFlat, contentId)
          const updatedComment = flattened.find(c => c.id === comment.id)
          if (updatedComment) {
            Object.assign(comment, updatedComment)
          }
          
          // 检查子评论点赞状态
          if (userStore.isLoggedIn && comment.allReplies.length > 0) {
            const replyIds = comment.allReplies.map(r => r.id)
            const likedResponse = await commentApi.batchCheckLiked(replyIds)
            const likedMap = likedResponse.data?.data || {}
            comment.allReplies.forEach(reply => {
              reply.isLiked = !!likedMap[reply.id]
            })
          }
        } catch (error) {
          console.warn('加载子评论失败:', error)
        }
      }
      
      contentItem.latestComments = hotComments
      
      // 批量检查一级评论点赞状态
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

// 发送评论（乐观更新，支持两级层级结构）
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
    createTime: new Date().toISOString(),
    parentId: null,
    level: 1,
    visibleReplies: [],
    allReplies: [],
    replyCount: 0
  }
  
  const existingComments = commentLists.value.get(item.id) || []
  commentLists.value.set(item.id, [optimisticComment, ...existingComments])
  
  // 记录操作前的状态（用于回滚）
  const oldCommentCount = item.commentCount || 0
  const oldComments = [...(commentLists.value.get(item.id) || [])]
  
  // 乐观更新评论数（原子性同步更新）
  const newCommentCount = oldCommentCount + 1
  item.commentCount = newCommentCount
  
  // 同步更新互动数据缓存中的commentCount
  const stats = interactionMap.value.get(item.id) || {}
  interactionMap.value.set(item.id, {
    ...stats,
    commentCount: newCommentCount
  })
  
  try {
    const response = await commentApi.addComment(item.id, text, null)
    const newComment = response.data?.data || response.data
    
    // 替换临时评论为真实评论
    const comments = commentLists.value.get(item.id) || []
    const index = comments.findIndex(c => c.id === optimisticComment.id)
    if (index >= 0) {
      const finalComment = {
        ...newComment,
        isLiked: false,
        level: 1,
        visibleReplies: [],
        allReplies: [],
        replyCount: 0
      }
      comments[index] = finalComment
      commentLists.value.set(item.id, comments)
      
      // 更新映射表
      commentMap.value.set(finalComment.id, finalComment)
    } else {
      // 如果找不到，添加到顶部
      const finalComment = {
        ...newComment,
        isLiked: false,
        level: 1,
        visibleReplies: [],
        allReplies: [],
        replyCount: 0
      }
      commentLists.value.set(item.id, [finalComment, ...comments.filter(c => c.id !== optimisticComment.id)])
      commentMap.value.set(finalComment.id, finalComment)
    }
    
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
    
    // 回滚乐观更新（原子性回滚：评论列表 + commentCount）
    commentLists.value.set(item.id, oldComments)
    item.commentCount = oldCommentCount
    
    // 回滚互动数据缓存
    const cachedStats = interactionMap.value.get(item.id) || {}
    interactionMap.value.set(item.id, {
      ...cachedStats,
      commentCount: oldCommentCount
    })
    
    uni.showToast({
      title: error.message || '发送失败，请重试',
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

// 加载更多回复（每次加载30条）
const loadMoreReplies = async (item, comment) => {
  if (comment.loadingReplies || !comment.hasMoreReplies) return
  
  comment.loadingReplies = true
  
  try {
    const currentCount = comment.visibleReplies.length
    const nextBatch = comment.allReplies.slice(currentCount, currentCount + 30)
    
    comment.visibleReplies = [...comment.visibleReplies, ...nextBatch]
    comment.hasMoreReplies = comment.visibleReplies.length < comment.allReplies.length
    
    // 检查新加载的回复点赞状态
    if (userStore.isLoggedIn && nextBatch.length > 0) {
      const replyIds = nextBatch.map(r => r.id)
      try {
        const likedResponse = await commentApi.batchCheckLiked(replyIds)
        const likedMap = likedResponse.data?.data || {}
        nextBatch.forEach(reply => {
          reply.isLiked = !!likedMap[reply.id]
        })
      } catch (error) {
        console.warn('检查回复点赞状态失败:', error)
      }
    }
  } catch (error) {
    console.error('加载更多回复失败:', error)
    uni.showToast({
      title: '加载回复失败',
      icon: 'none'
    })
  } finally {
    comment.loadingReplies = false
  }
}

// 回复点赞（操作由当前UI状态决定）
const handleReplyLike = async (reply, contentId) => {
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleReplyLike(reply, contentId)
  })
  if (!canProceed) return
  
  // 根据当前UI状态决定操作（状态驱动，而非点击意图）
  const currentIsLiked = reply.isLiked || false
  const oldLikeCount = reply.likeCount || 0
  
  // 乐观更新
  reply.isLiked = !currentIsLiked
  reply.likeCount = currentIsLiked 
    ? Math.max(0, oldLikeCount - 1)
    : oldLikeCount + 1
  
  try {
    // 根据当前状态决定操作
    if (currentIsLiked) {
      await commentApi.unlikeComment(reply.id)
    } else {
      await commentApi.likeComment(reply.id)
    }
  } catch (error) {
    console.error('回复点赞失败:', error)
    // 回滚乐观更新
    reply.isLiked = currentIsLiked
    reply.likeCount = oldLikeCount
  }
}

// 发送回复（乐观更新，支持两级层级结构）
const sendReply = async (item, targetComment) => {
  const text = item.replyInputText?.trim()
  if (!text || !item.id || !targetComment.id) return
  
  sendingComment.value = true
  
  // 确定父评论ID：如果回复的是子评论，则使用子评论的ID；否则使用一级评论的ID
  const parentId = targetComment.parentId || targetComment.id
  const isReplyToLevel1 = !targetComment.parentId
  
  // 找到对应的一级评论
  const comments = commentLists.value.get(item.id) || []
  const level1Comment = comments.find(c => {
    if (c.id === targetComment.id) return true
    return c.allReplies && c.allReplies.some(r => r.id === targetComment.id)
  })
  
  if (!level1Comment) {
    uni.showToast({
      title: '找不到父评论',
      icon: 'none'
    })
    sendingComment.value = false
    return
  }
  
  // 计算回复的层级
  const replyLevel = targetComment.level ? targetComment.level + 1 : 2
  
  // 乐观更新：创建临时回复
  const optimisticReply = {
    id: `temp_${Date.now()}`,
    userId: userStore.user.id,
    text: text,
    likeCount: 0,
    isLiked: false,
    createTime: new Date().toISOString(),
    parentId: parentId,
    level: replyLevel,
    quotedUserId: targetComment.userId,
    quotedUserName: getUserName(targetComment.userId)
  }
  
  // 添加到一级评论的子评论列表
  if (!level1Comment.allReplies) {
    level1Comment.allReplies = []
  }
  level1Comment.allReplies.push(optimisticReply)
  level1Comment.replyCount = level1Comment.allReplies.length
  
      // 如果当前可见回复少于3条，自动添加到可见列表
      if (!level1Comment.visibleReplies) {
        level1Comment.visibleReplies = []
      }
      if (level1Comment.visibleReplies.length < 3) {
        level1Comment.visibleReplies.push(optimisticReply)
      }
  
  // 记录操作前的状态（用于回滚）
  const oldCommentCount = item.commentCount || 0
  const oldAllReplies = [...(level1Comment.allReplies || [])]
  const oldVisibleReplies = [...(level1Comment.visibleReplies || [])]
  
  // 乐观更新评论数（原子性同步更新）
  const newCommentCount = oldCommentCount + 1
  item.commentCount = newCommentCount
  
  // 同步更新互动数据缓存中的commentCount
  const stats = interactionMap.value.get(item.id) || {}
  interactionMap.value.set(item.id, {
    ...stats,
    commentCount: newCommentCount
  })
  
  try {
    const response = await commentApi.addComment(item.id, text, parentId)
    const newReply = response.data?.data || response.data
    
    // 设置新回复的属性
    const finalReply = {
      ...newReply,
      isLiked: false,
      level: replyLevel,
      quotedUserId: targetComment.userId,
      quotedUserName: getUserName(targetComment.userId)
    }
    
    // 替换临时回复为真实回复
    const replyIndex = level1Comment.allReplies.findIndex(r => r.id === optimisticReply.id)
    if (replyIndex >= 0) {
      level1Comment.allReplies[replyIndex] = finalReply
      
      // 更新可见回复列表
      const visibleIndex = level1Comment.visibleReplies.findIndex(r => r.id === optimisticReply.id)
      if (visibleIndex >= 0) {
        level1Comment.visibleReplies[visibleIndex] = finalReply
      }
    }
    
    // 更新映射表
    commentMap.value.set(finalReply.id, finalReply)
    if (!commentChildrenMap.value.has(parentId)) {
      commentChildrenMap.value.set(parentId, [])
    }
    commentChildrenMap.value.get(parentId).push(finalReply)
    
    item.replyingTo = null
    item.replyInputText = ''
    
    uni.showToast({
      title: '回复成功',
      icon: 'success'
    })
  } catch (error) {
    console.error('发送回复失败:', error)
    
    // 回滚乐观更新（原子性回滚：回复列表 + commentCount）
    level1Comment.allReplies = oldAllReplies
    level1Comment.visibleReplies = oldVisibleReplies
    level1Comment.replyCount = oldAllReplies.length
    item.commentCount = oldCommentCount
    
    // 回滚互动数据缓存
    const cachedStats = interactionMap.value.get(item.id) || {}
    interactionMap.value.set(item.id, {
      ...cachedStats,
      commentCount: oldCommentCount
    })
    
    uni.showToast({
      title: error.message || '发送失败，请重试',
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


// 评论点赞（操作由当前UI状态决定）
const handleCommentLike = async (comment, contentId) => {
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleCommentLike(comment, contentId)
  })
  if (!canProceed) return
  
  // 根据当前UI状态决定操作（状态驱动，而非点击意图）
  const currentIsLiked = comment.isLiked || false
  const oldLikeCount = comment.likeCount || 0
  
  // 乐观更新
  comment.isLiked = !currentIsLiked
  comment.likeCount = currentIsLiked 
    ? Math.max(0, oldLikeCount - 1)
    : oldLikeCount + 1
  
  try {
    // 根据当前状态决定操作
    if (currentIsLiked) {
      await commentApi.unlikeComment(comment.id)
    } else {
      await commentApi.likeComment(comment.id)
    }
  } catch (error) {
    console.error('评论点赞失败:', error)
    // 回滚乐观更新
    comment.isLiked = currentIsLiked
    comment.likeCount = oldLikeCount
    
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

// 删除评论（乐观更新，同步更新commentCount）
const deleteComment = async (item, comment) => {
  // 检查登录状态
  const canProceed = await checkLoginAndIntercept('comment', () => {
    deleteComment(item, comment)
  })
  if (!canProceed) return
  
  // 确认删除
  uni.showModal({
    title: '确认删除',
    content: '确定要删除这条评论吗？',
    success: async (res) => {
      if (res.confirm) {
        // 记录操作前的状态（用于回滚）
        const oldCommentCount = item.commentCount || 0
        const oldComments = [...(commentLists.value.get(item.id) || [])]
        
        // 找到评论在列表中的位置
        const commentIndex = oldComments.findIndex(c => c.id === comment.id)
        if (commentIndex === -1) {
          // 如果是一级评论的子评论，需要从父评论的allReplies中移除
          const parentComment = oldComments.find(c => 
            c.allReplies && c.allReplies.some(r => r.id === comment.id)
          )
          if (parentComment) {
            const oldAllReplies = [...(parentComment.allReplies || [])]
            const oldVisibleReplies = [...(parentComment.visibleReplies || [])]
            
            // 乐观更新：立即从列表中移除
            parentComment.allReplies = parentComment.allReplies.filter(r => r.id !== comment.id)
            parentComment.visibleReplies = parentComment.visibleReplies.filter(r => r.id !== comment.id)
            parentComment.replyCount = parentComment.allReplies.length
            
            // 乐观更新评论数
            const newCommentCount = Math.max(0, oldCommentCount - 1)
            item.commentCount = newCommentCount
            
            // 同步更新互动数据缓存
            const stats = interactionMap.value.get(item.id) || {}
            interactionMap.value.set(item.id, {
              ...stats,
              commentCount: newCommentCount
            })
            
            try {
              await commentApi.deleteComment(comment.id)
              uni.showToast({
                title: '删除成功',
                icon: 'success'
              })
            } catch (error) {
              console.error('删除评论失败:', error)
              // 回滚乐观更新
              parentComment.allReplies = oldAllReplies
              parentComment.visibleReplies = oldVisibleReplies
              parentComment.replyCount = oldAllReplies.length
              item.commentCount = oldCommentCount
              
              // 回滚互动数据缓存
              const cachedStats = interactionMap.value.get(item.id) || {}
              interactionMap.value.set(item.id, {
                ...cachedStats,
                commentCount: oldCommentCount
              })
              
              uni.showToast({
                title: error.message || '删除失败，请重试',
                icon: 'none'
              })
            }
          }
        } else {
          // 一级评论
          // 乐观更新：立即从列表中移除
          const newComments = oldComments.filter(c => c.id !== comment.id)
          commentLists.value.set(item.id, newComments)
          
          // 乐观更新评论数（需要考虑该评论的所有子评论）
          const deletedCount = 1 + (comment.allReplies ? comment.allReplies.length : 0)
          const newCommentCount = Math.max(0, oldCommentCount - deletedCount)
          item.commentCount = newCommentCount
          
          // 同步更新互动数据缓存
          const stats = interactionMap.value.get(item.id) || {}
          interactionMap.value.set(item.id, {
            ...stats,
            commentCount: newCommentCount
          })
          
          try {
            await commentApi.deleteComment(comment.id)
            uni.showToast({
              title: '删除成功',
              icon: 'success'
            })
          } catch (error) {
            console.error('删除评论失败:', error)
            // 回滚乐观更新
            commentLists.value.set(item.id, oldComments)
            item.commentCount = oldCommentCount
            
            // 回滚互动数据缓存
            const cachedStats = interactionMap.value.get(item.id) || {}
            interactionMap.value.set(item.id, {
              ...cachedStats,
              commentCount: oldCommentCount
            })
            
            uni.showToast({
              title: error.message || '删除失败，请重试',
              icon: 'none'
            })
          }
        }
      }
    }
  })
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
  margin-bottom: 24rpx; // 12px间距
  
  &:last-child {
    margin-bottom: 0;
  }
}

.comment-main-inline {
  display: flex;
  gap: 12rpx;
}

.replies-list-inline {
  margin-left: 68rpx; // 56rpx头像 + 12rpx间距
  margin-top: 16rpx;
  padding-left: 16rpx;
  border-left: 2rpx solid #f0f0f0;
}

.reply-item-inline {
  display: flex;
  gap: 12rpx;
  margin-bottom: 16rpx;
  
  &.reply-level-2 {
    // 二级评论：字体略小，颜色稍浅
    .reply-text-inline {
      font-size: 24rpx; // 14px
      color: #666666;
    }
    .reply-author-inline {
      font-size: 24rpx;
    }
  }
  
  &.reply-level-3plus {
    // 三级及以上：与二级同级展示
    .reply-text-inline {
      font-size: 24rpx; // 14px
      color: #666666;
    }
    .reply-author-inline {
      font-size: 24rpx;
    }
  }
}

.reply-avatar-inline {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  flex-shrink: 0;
  cursor: pointer;
}

.reply-content-inline {
  flex: 1;
}

.reply-header-inline {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 6rpx;
}

.reply-author-inline {
  font-size: 26rpx;
  font-weight: 600;
  color: #333333;
}

.reply-time-inline {
  font-size: 22rpx;
  color: #999999;
}

.reply-text-inline {
  font-size: 26rpx;
  line-height: 1.6;
  color: #666666;
  margin-bottom: 8rpx;
  word-break: break-word;
  white-space: pre-wrap;
}

.reply-quoted-user {
  color: #2563eb;
  font-weight: 600;
  margin-right: 8rpx;
}

.reply-actions-inline {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 8rpx;
}

.view-more-replies-inline {
  margin-top: 12rpx;
  padding: 8rpx 0;
  color: #2563eb;
  font-size: 24rpx;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8rpx;
  
  &:active {
    opacity: 0.7;
  }
}

.loading-replies-icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.loading-icon {
  font-size: 20rpx;
  animation: rotate 1s linear infinite;
}

@keyframes rotate {
  from {
    transform: rotate(0deg);
  }
  to {
    transform: rotate(360deg);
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


