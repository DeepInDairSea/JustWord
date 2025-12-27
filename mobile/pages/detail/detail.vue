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
          <view :class="['action-item', { active: content?.isLiked }]" @click="handleLike">
            <text :class="['icon', { liked: content?.isLiked }]">❤️</text>
            <text class="count">{{ content?.likeCount || 0 }}</text>
          </view>
          <view :class="['action-item', { active: content?.isFavorited } ]" @click="handleFavorite">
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
                    @click="showReplyInput(comment, null)"
                  >
                    <text class="action-icon-small">💬</text>
                    <text class="action-text-small">回复</text>
                  </view>
                </view>
              </view>
            </view>
            
            <!-- 子评论（两级视觉层级，扁平化展示） -->
            <view v-if="comment.visibleReplies && comment.visibleReplies.length > 0" class="replies-list">
              <view 
                v-for="reply in comment.visibleReplies" 
                :key="reply.id"
                class="reply-item"
                :class="{ 'reply-level-2': reply.level === 2, 'reply-level-3plus': reply.level > 2 }"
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
                  <text class="reply-text">
                    <text v-if="reply.level > 2 && reply.quotedUserName" class="reply-quoted-user">
                      @{{ reply.quotedUserName }}
                    </text>
                    {{ reply.text }}
                  </text>
                  <view class="reply-actions">
                    <view 
                      class="comment-action-btn"
                      :class="{ 'active': reply.isLiked }"
                      @click="handleReplyLike(reply)"
                    >
                      <text class="action-icon-small">👍</text>
                      <text class="action-count-small">{{ reply.likeCount || 0 }}</text>
                    </view>
                    <view 
                      class="comment-action-btn"
                      @click="showReplyInput(reply, comment)"
                    >
                      <text class="action-icon-small">💬</text>
                      <text class="action-text-small">回复</text>
                    </view>
                  </view>
                </view>
              </view>
              
              <!-- 查看更多回复（仅当有超过3条子评论时显示） -->
              <view 
                v-if="comment.hasMoreReplies"
                class="view-more-replies"
                @click="loadMoreReplies(comment)"
              >
                <view v-if="comment.loadingReplies" class="loading-replies-icon">
                  <text class="loading-icon">⟳</text>
                </view>
                <text>{{ comment.loadingReplies ? '加载中...' : `查看更多回复 (${comment.replyCount - comment.visibleReplies.length})` }}</text>
              </view>
            </view>
            
            <!-- 回复输入框（统一在评论底部） -->
            <view v-if="replyingTo && (replyingTo === comment.id || (comment.allReplies && comment.allReplies.some(r => r.id === replyingTo)))" class="reply-input-box">
              <text class="reply-prefix">@{{ replyingTo === comment.id ? getUserName(comment.userId) : getUserName(safeGetComment(replyingTo)?.userId) }}</text>
              <input 
                class="reply-input-field" 
                v-model="replyInputText"
                placeholder="写下你的回复..."
                maxlength="500"
                @confirm="sendReply(replyingTo === comment.id ? comment : commentMap.value.get(replyingTo))"
              />
              <view 
                class="reply-send-btn" 
                :class="{ disabled: !replyInputText?.trim() || sendingComment }"
                @click="sendReply(replyingTo === comment.id ? comment : commentMap.value.get(replyingTo))"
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
          <view v-if="!loadingComments && commentCount === 0 && comments.length === 0" class="empty-comments">
            <text>暂无评论，快来抢沙发！</text>
          </view>
        </view>
      </view>
    </scroll-view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { getInteraction, setInteraction } from '../../src/stores/interaction'
import { safeGetComment } from '../../src/utils/commentCache'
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
const comments = ref([]) // 扁平化的一级评论列表
const commentPage = ref(1)
const commentPageSize = ref(20) // 每页20条
const hasMoreComments = ref(true)
const loadingComments = ref(false)
const commentCount = ref(0)
const commentInputText = ref('')
const replyInputText = ref('')
const replyingTo = ref(null) // 当前回复的评论ID
const replyingToParent = ref(null) // 当前回复的父评论ID（用于三级+评论）
const sendingComment = ref(false)

// 评论映射表（用于快速查找）
const commentMap = ref(new Map()) // id -> comment
const commentChildrenMap = ref(new Map()) // parentId -> comment[]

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
    // 合并本地持久化的互动状态，确保刷新后能立即恢复
    const snap = getInteraction(detail.id)
    if (Object.keys(snap).length) {
      content.value.likeCount = snap.likeCount ?? content.value.likeCount ?? 0
      content.value.favoriteCount = snap.favoriteCount ?? content.value.favoriteCount ?? 0
      content.value.commentCount = snap.commentCount ?? content.value.commentCount ?? 0
      content.value.isLiked = !!snap.hasLiked
      content.value.isFavorited = !!snap.hasFavorited
    }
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
  setInteraction(content.value.id, {
    likeCount: content.value.likeCount,
    hasLiked: content.value.isLiked
  })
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
  setInteraction(content.value.id, {
    favoriteCount: content.value.favoriteCount,
    hasFavorited: content.value.isFavorited
  })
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

// 扁平化评论数据，构建父子关系
const flattenComments = (allComments) => {
  // 重置映射表
  commentMap.value.clear()
  commentChildrenMap.value.clear()
  
  // 构建映射表
  allComments.forEach(comment => {
    commentMap.value.set(comment.id, comment)
    
    if (comment.parentId) {
      if (!commentChildrenMap.value.has(comment.parentId)) {
        commentChildrenMap.value.set(comment.parentId, [])
      }
      commentChildrenMap.value.get(comment.parentId).push(comment)
    }
  })
  
  // 分离一级评论和子评论
  const level1Comments = allComments.filter(c => !c.parentId)
  
  // 为每个一级评论处理子评论
  level1Comments.forEach(comment => {
    comment.visibleReplies = [] // 可见的子评论（最多3条）
    comment.allReplies = [] // 所有子评论（扁平化）
    comment.replyCount = 0 // 子评论总数
    comment.loadingReplies = false // 是否正在加载更多回复
    comment.hasMoreReplies = false // 是否还有更多回复
    comment.replyPage = 1 // 回复分页
    
    // 递归获取所有子评论（扁平化，按嵌套深度优先）
    const getAllChildren = (parentId, level = 1) => {
      const children = commentChildrenMap.value.get(parentId) || []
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
          const parentComment = commentMap.value.get(child.parentId)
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
  })
  
  return level1Comments
}

// 加载评论列表（分页，按热点排序）
// 第一页仅展示前2条一级评论，后续页正常分页
const loadComments = async (page = 1) => {
  if (!contentId.value || loadingComments.value) return
  
  loadingComments.value = true
  
  try {
    // 第一页只加载前2条一级评论
    const pageSize = page === 1 ? 2 : commentPageSize.value
    const response = await commentApi.getComments(contentId.value, page, pageSize)
    const data = response.data?.data || response.data
    const pageData = data?.records || data?.list || (Array.isArray(data) ? data : [])
    const total = data?.total || pageData.length
    
    // 为每个一级评论加载所有子评论（扁平化）
    for (const comment of pageData) {
      comment.isLiked = false
      comment.visibleReplies = []
      comment.allReplies = []
      comment.replyCount = 0
      comment.loadingReplies = false
      comment.hasMoreReplies = false
      comment.replyPage = 1
      
      // 加载所有子评论（扁平化）
      try {
        const repliesResponse = await commentApi.getRepliesPage(comment.id, 1, 1000) // 获取所有回复
        const repliesData = repliesResponse.data?.data || repliesResponse.data
        const allReplies = repliesData?.records || repliesData?.list || (Array.isArray(repliesData) ? repliesData : [])
        
        // 扁平化处理
        const allCommentsFlat = [comment, ...allReplies]
        const flattened = flattenComments(allCommentsFlat)
        
        // 找到当前评论并更新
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
    
        // 更新评论数（递归求和，包括子评论）
    commentCount.value = comments.value.reduce((sum, c) => sum + 1 + (c.allReplies ? c.allReplies.length : 0), 0)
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

// 加载更多回复（每次加载30条）
const loadMoreReplies = async (comment) => {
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
      const likedResponse = await commentApi.batchCheckLiked(replyIds)
      const likedMap = likedResponse.data?.data || {}
      nextBatch.forEach(reply => {
        reply.isLiked = !!likedMap[reply.id]
      })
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
const showReplyInput = async (comment, parentComment = null) => {
  const canProceed = await checkLoginAndIntercept('comment', () => {
    showReplyInput(comment, parentComment)
  })
  if (!canProceed) return
  
  replyingTo.value = comment.id
  replyingToParent.value = parentComment ? parentComment.id : null
  replyInputText.value = ''
}

// 发送回复
const sendReply = async (targetComment) => {
  const text = replyInputText.value?.trim()
  if (!text || !contentId.value || !targetComment.id) return
  
  sendingComment.value = true
  
  try {
    // 确定父评论ID：如果回复的是子评论，则使用子评论的ID；否则使用一级评论的ID
    const parentId = replyingToParent.value || targetComment.id
    
    const response = await commentApi.addComment(contentId.value, text, parentId)
    const newReply = response.data?.data || response.data
    
    // 找到对应的一级评论
    const level1Comment = comments.value.find(c => {
      if (c.id === targetComment.id) return true
      return c.allReplies.some(r => r.id === targetComment.id)
    })
    
    if (level1Comment) {
      // 设置新回复的属性
      newReply.isLiked = false
      newReply.level = targetComment.level ? targetComment.level + 1 : 2
      newReply.quotedUserId = targetComment.userId
      newReply.quotedUserName = getUserName(targetComment.userId)
      
      // 添加到所有回复列表
      level1Comment.allReplies.push(newReply)
      level1Comment.replyCount = level1Comment.allReplies.length
      
      // 如果当前可见回复少于3条，自动添加到可见列表
      if (level1Comment.visibleReplies.length < 3) {
        level1Comment.visibleReplies.push(newReply)
      }
      
      level1Comment.hasMoreReplies = level1Comment.allReplies.length > 3
      
      // 更新映射表
      commentMap.value.set(newReply.id, newReply)
      if (!commentChildrenMap.value.has(parentId)) {
        commentChildrenMap.value.set(parentId, [])
      }
      commentChildrenMap.value.get(parentId).push(newReply)
    }
    
    replyInputText.value = ''
    replyingTo.value = null
    replyingToParent.value = null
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
  replyingToParent.value = null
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
.action-item.active .count {
  color: #2563eb;
  font-weight: 600;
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

// 评论输入框
.comment-input-box {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 16rpx 0;
  margin-bottom: 24rpx;
  border-bottom: 1rpx solid #f0f0f0;
}

.comment-input-avatar {
  width: 56rpx;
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

.comment-send-btn {
  padding: 12rpx 24rpx;
  background-color: #2563eb;
  border-radius: 32rpx;
  color: #ffffff;
  font-size: 26rpx;
  cursor: pointer;
  
  &:active {
    background-color: #1d4ed8;
  }
  
  &.disabled {
    background-color: #cccccc;
    cursor: not-allowed;
  }
}

// 评论列表
.comments-list {
  margin-top: 16rpx;
}

.comment-item {
  margin-bottom: 32rpx;
  padding-bottom: 24rpx;
  border-bottom: 1rpx solid #f0f0f0;
  
  &:last-child {
    border-bottom: none;
  }
}

.comment-main {
  display: flex;
  gap: 12rpx;
}

.comment-avatar {
  width: 56rpx;
  height: 56rpx;
  border-radius: 50%;
  flex-shrink: 0;
  cursor: pointer;
}

.comment-content {
  flex: 1;
}

.comment-header {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 8rpx;
}

.comment-author {
  font-size: 28rpx;
  font-weight: 600;
  color: #333333;
}

.comment-time {
  font-size: 24rpx;
  color: #999999;
}

.comment-text {
  font-size: 28rpx;
  line-height: 1.6;
  color: #666666;
  margin-bottom: 12rpx;
  word-break: break-word;
  white-space: pre-wrap;
}

.comment-actions {
  display: flex;
  align-items: center;
  gap: 24rpx;
}

.comment-action-btn {
  display: flex;
  align-items: center;
  gap: 8rpx;
  cursor: pointer;
  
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

// 子评论
.replies-list {
  margin-left: 68rpx; // 56rpx头像 + 12rpx间距
  margin-top: 16rpx;
  padding-left: 16rpx;
  border-left: 2rpx solid #f0f0f0;
}

.reply-item {
  display: flex;
  gap: 12rpx;
  margin-bottom: 16rpx;
  
  &.reply-level-2 {
    // 二级评论：字体略小，颜色稍浅
    .reply-text {
      font-size: 24rpx;
      color: #666666;
    }
    .reply-author {
      font-size: 24rpx;
    }
  }
  
  &.reply-level-3plus {
    // 三级及以上：与二级同级展示
    .reply-text {
      font-size: 24rpx;
      color: #666666;
    }
    .reply-author {
      font-size: 24rpx;
    }
  }
}

.reply-avatar {
  width: 48rpx;
  height: 48rpx;
  border-radius: 50%;
  flex-shrink: 0;
  cursor: pointer;
}

.reply-content {
  flex: 1;
}

.reply-header {
  display: flex;
  align-items: center;
  gap: 12rpx;
  margin-bottom: 6rpx;
}

.reply-author {
  font-size: 26rpx;
  font-weight: 600;
  color: #333333;
}

.reply-time {
  font-size: 22rpx;
  color: #999999;
}

.reply-text {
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

.reply-actions {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 8rpx;
}

.view-more-replies {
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

.no-more-replies {
  margin-top: 12rpx;
  padding: 8rpx 0;
  color: #999999;
  font-size: 24rpx;
  text-align: center;
}

// 回复输入框
.reply-input-box {
  margin-left: 68rpx;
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
</style>

