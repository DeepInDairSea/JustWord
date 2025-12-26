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
        <view class="section-title">评论 ({{ commentCount }})</view>
        
        <!-- 评论输入框 -->
        <view v-if="userStore.isLoggedIn" class="comment-input-box">
          <image 
            class="comment-input-avatar" 
            :src="userStore.user?.avatar || '/static/default-avatar.png'" 
            mode="aspectFill"
          />
          <input 
            class="comment-input-field" 
            v-model="commentInputText"
            placeholder="写下你的评论..."
            maxlength="500"
            @focus="handleCommentInputFocus"
            @confirm="sendComment"
          />
          <view 
            class="comment-send-btn" 
            :class="{ disabled: !commentInputText?.trim() || sendingComment }"
            @click="sendComment"
          >
            <text>发送</text>
          </view>
        </view>
        
        <!-- 评论列表 -->
        <view class="comments-list">
          <view 
            v-for="comment in comments" 
            :key="comment.id"
            class="comment-item"
          >
            <!-- 一级评论 -->
            <view class="comment-main">
              <image 
                class="comment-avatar" 
                :src="getUserAvatar(comment.userId)" 
                mode="aspectFill"
                @click="goToUserProfile(comment.userId)"
              />
              <view class="comment-content">
                <view class="comment-header">
                  <text class="comment-author">{{ getUserName(comment.userId) }}</text>
                  <text class="comment-time">{{ formatTime(comment.createTime) }}</text>
                </view>
                <text class="comment-text">{{ comment.text }}</text>
                <view class="comment-actions">
                  <view 
                    class="comment-action-btn"
                    :class="{ 'active': comment.isLiked }"
                    @click="handleCommentLike(comment)"
                  >
                    <text class="action-icon-small">👍</text>
                    <text class="action-count-small">{{ comment.likeCount || 0 }}</text>
                  </view>
                  <view 
                    class="comment-action-btn"
                    @click="showReplyInput(comment)"
                  >
                    <text class="action-icon-small">💬</text>
                    <text class="action-text-small">回复</text>
                  </view>
                </view>
              </view>
            </view>
            
            <!-- 子评论（默认显示前2条） -->
            <view v-if="comment.replies && comment.replies.length > 0" class="replies-list">
              <view 
                v-for="reply in (comment.showAllReplies ? comment.replies : comment.replies.slice(0, 2))" 
                :key="reply.id"
                class="reply-item"
              >
                <image 
                  class="reply-avatar" 
                  :src="getUserAvatar(reply.userId)" 
                  mode="aspectFill"
                  @click="goToUserProfile(reply.userId)"
                />
                <view class="reply-content">
                  <view class="reply-header">
                    <text class="reply-author">{{ getUserName(reply.userId) }}</text>
                    <text class="reply-time">{{ formatTime(reply.createTime) }}</text>
                  </view>
                  <text class="reply-text">{{ reply.text }}</text>
                  <view class="reply-actions">
                    <view 
                      class="comment-action-btn"
                      :class="{ 'active': reply.isLiked }"
                      @click="handleReplyLike(reply)"
                    >
                      <text class="action-icon-small">👍</text>
                      <text class="action-count-small">{{ reply.likeCount || 0 }}</text>
                    </view>
                  </view>
                </view>
              </view>
              
              <!-- 查看更多回复 -->
              <view 
                v-if="comment.replies.length > 2 && !comment.showAllReplies"
                class="view-more-replies"
                @click="loadAllReplies(comment)"
              >
                <text>查看更多回复 ({{ comment.replies.length - 2 }})</text>
              </view>
            </view>
            
            <!-- 回复输入框 -->
            <view v-if="replyingTo === comment.id" class="reply-input-box">
              <text class="reply-prefix">@{{ getUserName(comment.userId) }}</text>
              <input 
                class="reply-input-field" 
                v-model="replyInputText"
                placeholder="写下你的回复..."
                maxlength="500"
                @confirm="sendReply(comment)"
              />
              <view 
                class="reply-send-btn" 
                :class="{ disabled: !replyInputText?.trim() || sendingComment }"
                @click="sendReply(comment)"
              >
                <text>发送</text>
              </view>
              <text class="reply-cancel" @click="cancelReply">取消</text>
            </view>
          </view>
          
          <!-- 加载更多 -->
          <view 
            v-if="hasMoreComments && !loadingComments"
            class="load-more-comments"
            @click="loadMoreComments"
          >
            <text>加载更多评论</text>
          </view>
          <view v-if="loadingComments" class="loading-comments">
            <text>加载中...</text>
          </view>
          
          <!-- 空状态 -->
          <view v-if="!loadingComments && comments.length === 0" class="empty-comments">
            <text>暂无评论，快来抢沙发！</text>
          </view>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { useUserStore } from '../../stores/user'
import { contentApi, likeApi, favoriteApi, userApi, commentApi } from '../../api/request'
import { onLoad } from '@dcloudio/uni-app'
import { checkLoginAndIntercept } from '../../utils/authGuard'

const userStore = useUserStore()

const contentId = ref(null)
const content = ref(null)
const loading = ref(false)

// 用户缓存
const userCache = ref(new Map())

// 评论相关
const comments = ref([])
const commentPage = ref(1)
const commentPageSize = ref(20) // 每页20条
const hasMoreComments = ref(true)
const loadingComments = ref(false)
const commentCount = ref(0)
const commentInputText = ref('')
const replyInputText = ref('')
const replyingTo = ref(null)
const sendingComment = ref(false)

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
    commentCount.value = detail.commentCount || 0
    
    // 加载作者信息
    if (detail && detail.userId) {
      await loadUserProfile(detail.userId)
    }
    
    // 加载评论列表
    await loadComments(1)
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
  
  // 乐观更新：立即更新UI
  const wasLiked = content.value.isLiked
  const oldLikeCount = content.value.likeCount || 0
  
  content.value.isLiked = !wasLiked
  content.value.likeCount = wasLiked 
    ? Math.max(0, oldLikeCount - 1)
    : oldLikeCount + 1

  try {
    // 发送请求到后端
    if (wasLiked) {
      await likeApi.unlikeContent(content.value.id)
    } else {
      await likeApi.likeContent(content.value.id)
    }
    // 请求成功，UI已经更新，无需额外操作
  } catch (error) {
    console.error('点赞失败:', error)
    // 回滚乐观更新
    content.value.isLiked = wasLiked
    content.value.likeCount = oldLikeCount
    
    uni.showToast({
      title: '操作失败，请重试',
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
  
  // 乐观更新：立即更新UI
  const wasFavorited = content.value.isFavorited
  const oldFavoriteCount = content.value.favoriteCount || 0
  
  content.value.isFavorited = !wasFavorited
  content.value.favoriteCount = wasFavorited 
    ? Math.max(0, oldFavoriteCount - 1)
    : oldFavoriteCount + 1

  try {
    // 发送请求到后端
    if (wasFavorited) {
      await favoriteApi.unfavoriteContent(content.value.id)
    } else {
      await favoriteApi.favoriteContent(content.value.id)
    }
    // 请求成功，UI已经更新，无需额外操作
  } catch (error) {
    console.error('收藏失败:', error)
    // 回滚乐观更新
    content.value.isFavorited = wasFavorited
    content.value.favoriteCount = oldFavoriteCount
    uni.showToast({
      title: '操作失败',
      icon: 'none'
    })
  }
}

// 加载评论列表（分页，按热点排序）
const loadComments = async (page = 1) => {
  if (!contentId.value || loadingComments.value) return
  
  loadingComments.value = true
  
  try {
    const response = await commentApi.getComments(contentId.value, page, commentPageSize.value)
    const data = response.data?.data || response.data
    const pageData = data?.records || data?.list || (Array.isArray(data) ? data : [])
    const total = data?.total || pageData.length
    
    // 为每个评论加载前2条子评论
    for (const comment of pageData) {
      comment.replies = []
      comment.showAllReplies = false
      comment.isLiked = false
      
      // 加载前2条子评论
      try {
        const repliesResponse = await commentApi.getReplies(comment.id, 2)
        const repliesData = repliesResponse.data?.data || repliesResponse.data
        comment.replies = Array.isArray(repliesData) ? repliesData : []
        
        // 检查子评论点赞状态
        if (userStore.isLoggedIn && comment.replies.length > 0) {
          const replyIds = comment.replies.map(r => r.id)
          const likedResponse = await commentApi.batchCheckLiked(replyIds)
          const likedMap = likedResponse.data?.data || {}
          comment.replies.forEach(reply => {
            reply.isLiked = !!likedMap[reply.id]
          })
        }
      } catch (error) {
        console.warn('加载子评论失败:', error)
      }
    }
    
    // 检查一级评论点赞状态
    if (userStore.isLoggedIn && pageData.length > 0) {
      const commentIds = pageData.map(c => c.id)
      try {
        const likedResponse = await commentApi.batchCheckLiked(commentIds)
        const likedMap = likedResponse.data?.data || {}
        pageData.forEach(comment => {
          comment.isLiked = !!likedMap[comment.id]
        })
      } catch (error) {
        console.warn('检查评论点赞状态失败:', error)
      }
    }
    
    if (page === 1) {
      comments.value = pageData
    } else {
      comments.value = [...comments.value, ...pageData]
    }
    
    commentPage.value = page
    hasMoreComments.value = comments.value.length < total
    
    // 更新评论数
    if (page === 1) {
      commentCount.value = total
    }
  } catch (error) {
    console.error('加载评论失败:', error)
    uni.showToast({
      title: '加载评论失败',
      icon: 'none'
    })
  } finally {
    loadingComments.value = false
  }
}

// 加载更多评论
const loadMoreComments = () => {
  if (!hasMoreComments.value || loadingComments.value) return
  loadComments(commentPage.value + 1)
}

// 加载所有子评论
const loadAllReplies = async (comment) => {
  if (comment.showAllReplies) return
  
  try {
    const response = await commentApi.getRepliesPage(comment.id, 1, 1000) // 获取所有回复
    const data = response.data?.data || response.data
    const repliesData = data?.records || data?.list || (Array.isArray(data) ? data : [])
    
    comment.replies = repliesData
    comment.showAllReplies = true
    
    // 检查点赞状态
    if (userStore.isLoggedIn && comment.replies.length > 0) {
      const replyIds = comment.replies.map(r => r.id)
      const likedResponse = await commentApi.batchCheckLiked(replyIds)
      const likedMap = likedResponse.data?.data || {}
      comment.replies.forEach(reply => {
        reply.isLiked = !!likedMap[reply.id]
      })
    }
  } catch (error) {
    console.error('加载所有回复失败:', error)
    uni.showToast({
      title: '加载回复失败',
      icon: 'none'
    })
  }
}

// 发送评论
const sendComment = async () => {
  const text = commentInputText.value?.trim()
  if (!text || !contentId.value) return
  
  const canProceed = await checkLoginAndIntercept('comment', () => {
    sendComment()
  })
  if (!canProceed) return
  
  sendingComment.value = true
  
  try {
    const response = await commentApi.addComment(contentId.value, text, null)
    const newComment = response.data?.data || response.data
    
    // 添加到列表顶部
    newComment.replies = []
    newComment.showAllReplies = false
    newComment.isLiked = false
    comments.value = [newComment, ...comments.value]
    
    commentInputText.value = ''
    commentCount.value = (commentCount.value || 0) + 1
    
    uni.showToast({
      title: '评论成功',
      icon: 'success'
    })
  } catch (error) {
    console.error('发送评论失败:', error)
    uni.showToast({
      title: error.message || '评论失败',
      icon: 'none'
    })
  } finally {
    sendingComment.value = false
  }
}

// 显示回复输入框
const showReplyInput = async (comment) => {
  const canProceed = await checkLoginAndIntercept('comment', () => {
    showReplyInput(comment)
  })
  if (!canProceed) return
  
  replyingTo.value = comment.id
  replyInputText.value = ''
}

// 发送回复
const sendReply = async (parentComment) => {
  const text = replyInputText.value?.trim()
  if (!text || !contentId.value || !parentComment.id) return
  
  sendingComment.value = true
  
  try {
    const response = await commentApi.addComment(contentId.value, text, parentComment.id)
    const newReply = response.data?.data || response.data
    
    // 添加到父评论的回复列表
    if (!parentComment.replies) {
      parentComment.replies = []
    }
    newReply.isLiked = false
    parentComment.replies.push(newReply)
    parentComment.showAllReplies = true // 展开显示所有回复
    
    replyInputText.value = ''
    replyingTo.value = null
    commentCount.value = (commentCount.value || 0) + 1
    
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
const cancelReply = () => {
  replyingTo.value = null
  replyInputText.value = ''
}

// 评论点赞
const handleCommentLike = async (comment) => {
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleCommentLike(comment)
  })
  if (!canProceed) return
  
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
    comment.isLiked = wasLiked
    comment.likeCount = wasLiked 
      ? (comment.likeCount || 0) + 1
      : Math.max(0, (comment.likeCount || 0) - 1)
  }
}

// 回复点赞
const handleReplyLike = async (reply) => {
  const canProceed = await checkLoginAndIntercept('like', () => {
    handleReplyLike(reply)
  })
  if (!canProceed) return
  
  const wasLiked = reply.isLiked
  reply.isLiked = !wasLiked
  reply.likeCount = wasLiked 
    ? Math.max(0, (reply.likeCount || 0) - 1)
    : (reply.likeCount || 0) + 1
  
  try {
    if (wasLiked) {
      await commentApi.unlikeComment(reply.id)
    } else {
      await commentApi.likeComment(reply.id)
    }
  } catch (error) {
    console.error('回复点赞失败:', error)
    reply.isLiked = wasLiked
    reply.likeCount = wasLiked 
      ? (reply.likeCount || 0) + 1
      : Math.max(0, (reply.likeCount || 0) - 1)
  }
}

// 评论输入框聚焦
const handleCommentInputFocus = () => {
  setTimeout(() => {
    const query = uni.createSelectorQuery()
    query.select('.comment-input-box').boundingClientRect((data) => {
      if (data) {
        uni.pageScrollTo({
          scrollTop: data.top - 200,
          duration: 300
        })
      }
    }).exec()
  }, 300)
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

