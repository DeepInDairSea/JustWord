<template>
  <div class="user-center" :style="{ backgroundImage: `url(${selectedBackground})` }">
    <el-container>
      <el-header class="header">
        <div class="header-content">
          <div class="header-left">
            <el-button class="back-btn" @click="$router.back()" :icon="ArrowLeft">
              返回
            </el-button>
            <h2>{{ isStatisticsMode ? '数据统计' : isLikeMode ? '我的点赞' : isFavoriteMode ? '我的收藏' : '个人主页' }}</h2>
          </div>
        </div>
      </el-header>

      <el-main class="main-content">
        <div class="profile-wrapper" v-loading="loadingUser">
          <div class="cover"></div>
          <div class="profile-info">
            <div class="profile-main">
              <div class="avatar-area">
                <el-avatar :src="user?.avatar" :size="120" class="avatar-border" />
                <el-tag v-if="isSelf" type="danger" effect="dark" class="self-badge">ME</el-tag>
              </div>
              <div class="info-content">
                <div class="info-header">
                  <div>
                    <div class="nickname">{{ user?.nickname || user?.username }}</div>
                    <div class="username">@{{ user?.username }}</div>
                  </div>
                  <template v-if="!isSelf">
                    <div class="action-row">
                      <!-- 与全站统一的关注按钮风格 -->
                      <FollowBadge
                        :user-id="viewedUserId!"
                        :profile="user || undefined"
                      />
                      <!-- 私信按钮：跳转到消息模块 -->
                      <el-button
                        class="pm-btn"
                        size="small"
                        type="primary"
                        @click="goToPrivateMessages"
                      >
                        私信
                      </el-button>
                    </div>
                  </template>
                </div>
                <p class="bio">{{ user?.bio || '这位用户还没有简介~' }}</p>
              </div>
            </div>
            <div class="meta-grid">
              <div class="meta-item">
                <span class="label">昵称</span>
                <span class="value">{{ user?.nickname || '未设置' }}</span>
              </div>
              <div class="meta-item">
                <span class="label">邮箱</span>
                <span class="value">{{ user?.email || '未绑定' }}</span>
              </div>
              <div class="meta-item">
                <span class="label">言龄</span>
                <span class="value">{{ getWordAge(user?.createTime) }}</span>
              </div>
              <div class="meta-item">
                <span class="label">最新发布</span>
                <span class="value">{{ formatDate(user?.updateTime) }}</span>
              </div>
            </div>
          <el-button
            v-if="isSelf"
            class="edit-floating-btn"
            @click="$router.push('/profile')"
          >
            编辑资料
          </el-button>
          </div>
        </div>

        <div class="content-wrapper">
          <!-- 数据统计展示 -->
          <div v-if="isStatisticsMode" class="statistics-section" v-loading="loadingStatistics">
            <div class="statistics-header">
              <h3>数据概览</h3>
              <el-button 
                type="primary" 
                :icon="Refresh" 
                @click="refreshStatistics"
                :loading="refreshingStatistics"
              >
                刷新数据
              </el-button>
            </div>
            
            <div class="statistics-grid">
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);">
                  <el-icon><Document /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.contentCount || 0 }}</div>
                  <div class="stat-label">发布内容</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #f093fb 0%, #f5576c 100%);">
                  <el-icon><StarFilled /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.likeCount || 0 }}</div>
                  <div class="stat-label">获得点赞</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);">
                  <el-icon><Star /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.favoriteCount || 0 }}</div>
                  <div class="stat-label">获得收藏</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #43e97b 0%, #38f9d7 100%);">
                  <el-icon><View /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ formatNumber(statistics?.viewCount || 0) }}</div>
                  <div class="stat-label">总浏览量</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #fa709a 0%, #fee140 100%);">
                  <el-icon><UserFilled /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.followerCount || 0 }}</div>
                  <div class="stat-label">粉丝数</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #30cfd0 0%, #330867 100%);">
                  <el-icon><UserIcon /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.followingCount || 0 }}</div>
                  <div class="stat-label">关注数</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #a8edea 0%, #fed6e3 100%);">
                  <el-icon><ChatLineRound /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.commentCount || 0 }}</div>
                  <div class="stat-label">收到评论</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #ffecd2 0%, #fcb69f 100%);">
                  <el-icon><Star /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.myFavoriteCount || 0 }}</div>
                  <div class="stat-label">我的收藏</div>
                </div>
              </div>
              
              <div class="stat-card">
                <div class="stat-icon" style="background: linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%);">
                  <el-icon><StarFilled /></el-icon>
                </div>
                <div class="stat-content">
                  <div class="stat-value">{{ statistics?.myLikeCount || 0 }}</div>
                  <div class="stat-label">我的喜欢</div>
                </div>
              </div>
            </div>
          </div>
          
          <!-- 搜索和筛选区域 -->
          <div v-if="!isStatisticsMode" class="search-filter-section">
            <!-- 搜索框 -->
            <div class="search-box">
              <el-input
                v-model="searchKeyword"
                placeholder="搜索内容..."
                clearable
                @clear="handleClear"
                @keyup.enter="confirmSearch"
              >
                <template #prefix>
                  <el-icon><Search /></el-icon>
                </template>
                <template #append>
                  <el-button class="confirm-btn" type="danger" @click="confirmSearch">搜索</el-button>
                </template>
              </el-input>
            </div>

            <!-- 条件查询和排序 -->
            <div class="filter-controls">
              <el-select
                v-model="filterType"
                placeholder="内容类型"
                clearable
                @change="handleFilterChange"
              >
                <el-option label="全部类型" value="" />
                <el-option label="文字" value="text" />
                <el-option label="图片" value="image" />
                <el-option label="视频" value="video" />
              </el-select>

              <el-date-picker
                v-model="dateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                @change="handleFilterChange"
              />

              <el-select
                v-model="sortBy"
                placeholder="排序方式"
                @change="handleFilterChange"
              >
                <el-option label="最新发布" value="createTime_desc" />
                <el-option label="最早发布" value="createTime_asc" />
                <el-option label="热度最高" value="viewCount_desc" />
                <el-option label="点赞最多" value="likeCount_desc" />
              </el-select>
            </div>
          </div>

          <!-- 内容标签切换 -->
          <div v-if="!isStatisticsMode && !isSelf" class="content-tabs-nav">
            <el-button 
              :type="!isUserFavoriteMode && !isUserLikeMode ? 'primary' : 'default'"
              @click="router.push(`/user/${viewedUserId}`)"
            >
              发布内容
            </el-button>
            <el-button 
              :type="isUserLikeMode ? 'primary' : 'default'"
              @click="router.push(`/user/${viewedUserId}?mode=user-likes`)"
            >
              用户喜欢
            </el-button>
            <el-button 
              :type="isUserFavoriteMode ? 'primary' : 'default'"
              @click="router.push(`/user/${viewedUserId}?mode=user-favorites`)"
            >
              用户收藏
            </el-button>
          </div>

          <div class="content-list" v-loading="loadingContent">
            <el-empty 
              v-if="contents.length === 0 && !loadingContent" 
              :description="getEmptyDescription()" 
            />

            <el-card
              v-for="item in contents"
              :key="item.id"
              class="content-card"
              shadow="never"
            >
              <div class="content-header">
                <div class="content-author">
                  <el-avatar 
                    :src="getAuthorAvatar(item)" 
                    :size="44" 
                    class="author-avatar"
                    @click.stop="goToAuthorProfile(item.userId)"
                  />
                  <div 
                    class="content-author-info"
                    @click.stop="goToAuthorProfile(item.userId)"
                  >
                    <div class="name-row">
                      <span class="nickname">{{ getAuthorDisplayName(item) }}</span>
                      <el-tag
                        v-if="item.userId === userStore.user?.id"
                        size="small"
                        class="self-tag"
                      >
                        我
                      </el-tag>
                    </div>
                    <span class="username">@{{ getAuthorUsername(item) }}</span>
                  </div>
                </div>
                <div class="content-actions">
                  <span class="content-time">{{ formatTime(item.createTime) }}</span>
                  <el-button
                    v-if="isFavoriteMode"
                    type="danger"
                    link
                    size="small"
                    @click="handleUnfavorite(item.id)"
                    :loading="unfavoriteLoading[item.id]"
                  >
                    <el-icon><StarFilled /></el-icon>
                    取消收藏
                  </el-button>
                  <el-button
                    v-if="isLikeMode"
                    type="danger"
                    link
                    size="small"
                    @click="handleUnlike(item.id)"
                    :loading="unlikeLoading[item.id]"
                  >
                    <el-icon><StarFilled /></el-icon>
                    取消点赞
                  </el-button>
                </div>
              </div>
              <div class="content-text">
                <span v-if="item.highlightedText" v-html="item.highlightedText"></span>
                <span v-else v-html="item.text"></span>
              </div>
              <div class="content-footer">
                <span class="stat-item">
                  <el-icon><View /></el-icon>
                  {{ item.viewCount }}
                </span>
                <span
                  v-if="userStore.isLoggedIn"
                  class="stat-item like-item"
                  :class="{ 'is-liked': likeStatus[item.id] }"
                  @click.stop="toggleLike(item.id)"
                >
                  <el-icon class="like-icon">
                    <!-- 已点赞：实心大拇指 -->
                    <svg v-if="likeStatus[item.id]" viewBox="0 0 24 24" width="1em" height="1em" fill="currentColor" xmlns="http://www.w3.org/2000/svg">
                      <path d="M7.5 21H2a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1h2.5l1.5-4.5c.3-1 1.2-1.7 2.2-1.7h.6c.3 0 .6.1.8.3l4.4 3.7c.3.3.5.7.5 1.1v8.1c0 .8-.6 1.4-1.4 1.4h-4.7zm13-6h-3.5c-.3 0-.5.2-.5.5v5c0 .3.2.5.5.5h3.5c.8 0 1.5-.7 1.5-1.5v-3c0-.8-.7-1.5-1.5-1.5z"/>
                    </svg>
                    <!-- 未点赞：空心大拇指 -->
                    <svg v-else viewBox="0 0 24 24" width="1em" height="1em" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" xmlns="http://www.w3.org/2000/svg">
                      <path d="M7.5 21H2a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1h2.5l1.5-4.5c.3-1 1.2-1.7 2.2-1.7h.6c.3 0 .6.1.8.3l4.4 3.7c.3.3.5.7.5 1.1v8.1c0 .8-.6 1.4-1.4 1.4h-4.7zm13-6h-3.5c-.3 0-.5.2-.5.5v5c0 .3.2.5.5.5h3.5c.8 0 1.5-.7 1.5-1.5v-3c0-.8-.7-1.5-1.5-1.5z"/>
                    </svg>
                  </el-icon>
                  {{ item.likeCount ?? 0 }}
                </span>
                <span
                  v-else
                  class="stat-item"
                >
                  <el-icon class="like-icon">
                    <svg viewBox="0 0 24 24" width="1em" height="1em" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" xmlns="http://www.w3.org/2000/svg">
                      <path d="M7.5 21H2a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1h2.5l1.5-4.5c.3-1 1.2-1.7 2.2-1.7h.6c.3 0 .6.1.8.3l4.4 3.7c.3.3.5.7.5 1.1v8.1c0 .8-.6 1.4-1.4 1.4h-4.7zm13-6h-3.5c-.3 0-.5.2-.5.5v5c0 .3.2.5.5.5h3.5c.8 0 1.5-.7 1.5-1.5v-3c0-.8-.7-1.5-1.5-1.5z"/>
                    </svg>
                  </el-icon>
                  {{ item.likeCount ?? 0 }}
                </span>
                <span
                  v-if="userStore.isLoggedIn && (isLikeMode || !isFavoriteMode)"
                  class="stat-item favorite-item"
                  :class="{ 'is-favorited': favoriteStatus[item.id] }"
                  @click.stop="toggleFavorite(item.id)"
                >
                  <el-icon>
                    <StarFilled v-if="favoriteStatus[item.id]" />
                    <Star v-else />
                  </el-icon>
                  {{ favoriteCounts[item.id] ?? 0 }}
                </span>
              </div>
            </el-card>
            <!-- todo -->
          </div>
        </div>
      </el-main>

      <teleport to="body">
        <el-pagination
          v-if="total > 0"
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[5, 10, 20]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadContents"
          @size-change="handleSizeChange"
          :class="['pagination', { 'pagination-bounce': paginationBounce }]"
        />
      </teleport>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft, View, Star, StarFilled, Search, Refresh, Document, UserFilled, User as UserIcon, ChatLineRound } from '@element-plus/icons-vue'
import FollowBadge from '@/components/common/FollowBadge.vue'

// 随机背景图片
const backgroundImages = [
  'https://d00.paixin.com/thumbs/1683844/23082334/staff_1024.jpg',
  'https://bpic.588ku.com/video_listen/588ku_pic/24/05/10/8e9c7670704dee84e3f4b80dd487b6f7_snapshot_t0.jpg'
]
const selectedBackground = ref(backgroundImages[Math.floor(Math.random() * backgroundImages.length)])
import { useUserStore } from '@/stores/user'
import { getUserById, getUserStatistics, refreshUserStatistics, type UserStatistics } from '@/api/user'
import { getUserContentList } from '@/api/content'
import { getFavoriteContents, getUserFavoriteContents, removeFavorite, addFavorite } from '@/api/favorite'
import { getLikeContents, getUserLikeContents, removeLike, addLike } from '@/api/like'
import { batchGetContentStatus } from '@/api/contentStatus'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import type { User } from '@/types/user'
import type { Content } from '@/types/content'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const user = ref<User | null>(null)
const loadingUser = ref(false)
// const followLoading = ref(false) // 关注加载状态由 FollowBadge 内部处理
const loadingContent = ref(false)
const contents = ref<Content[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const isFollowing = ref(false)
const paginationBounce = ref(false)
const paginationPanelBounceTimer = ref<number | undefined>(undefined)
const unfavoriteLoading = ref<Record<number, boolean>>({})
const unlikeLoading = ref<Record<number, boolean>>({})

// 统计数据相关
const statistics = ref<UserStatistics | null>(null)
const loadingStatistics = ref(false)
const refreshingStatistics = ref(false)

const DEFAULT_AVATAR = 'https://via.placeholder.com/100'
const getAuthorAvatar = (item: Content) => item.avatar || DEFAULT_AVATAR
const getAuthorDisplayName = (item: Content) => item.nickname || item.username || `用户${item.userId}`
const getAuthorUsername = (item: Content) => item.username || `user_${item.userId}`

// 收藏和点赞状态
const favoriteStatus = ref<Record<number, boolean>>({})
const favoriteCounts = ref<Record<number, number>>({})
const likeStatus = ref<Record<number, boolean>>({})

// 搜索和筛选相关
const searchKeyword = ref('')
const filterType = ref('')
const dateRange = ref<[Date, Date] | null>(null)
const sortBy = ref('createTime_desc')

const viewedUserIdRef = ref<number | null>(null)
const viewedUserId = computed(() => {
  // 收藏模式或点赞模式下，使用当前登录用户ID
  if ((isFavoriteMode.value || isLikeMode.value) && userStore.user?.id) {
    return userStore.user.id
  }
  // 个人主页模式：优先使用路由参数，其次使用 ref
  const routeId = Number(route.params.id || route.query.id)
  if (routeId) {
    return routeId
  }
  return viewedUserIdRef.value
})
const isSelf = computed(() => viewedUserId.value === userStore.user?.id)
const isFavoriteMode = computed(() => {
  // 查看自己的收藏
  if (route.query.mode === 'favorites' || route.path.includes('/favorites')) {
    return isSelf.value
  }
  return false
})
const isLikeMode = computed(() => {
  // 查看自己的点赞
  if (route.query.mode === 'likes' || route.path.includes('/likes')) {
    return isSelf.value
  }
  return false
})
const isUserFavoriteMode = computed(() => route.query.mode === 'user-favorites')
const isUserLikeMode = computed(() => route.query.mode === 'user-likes')
const isStatisticsMode = computed(() => route.query.mode === 'statistics' || route.path.includes('/statistics'))

const loadUser = async () => {
  // 收藏模式或点赞模式下，使用当前登录用户的信息
  if (isFavoriteMode.value || isLikeMode.value) {
    if (!userStore.user?.id) {
      ElMessage.error('请先登录')
      router.push('/login')
      return
    }
    viewedUserIdRef.value = userStore.user.id
    // 收藏模式或点赞模式下，直接使用 localStorage 的用户信息，不向后端请求
    user.value = userStore.user
    isFollowing.value = false // 自己不能关注自己
    return
  }
  
  // 查看自己的主页时，也使用 localStorage 的用户信息
  const targetUserId = Number(route.params.id || route.query.id)
  if (targetUserId && userStore.user?.id === targetUserId) {
    // 查看自己的主页，使用 localStorage 的用户信息
    viewedUserIdRef.value = targetUserId
    user.value = userStore.user
    isFollowing.value = false
    return
  }
  
  // 查看其他用户的主页，需要向后端请求
  if (targetUserId) {
    viewedUserIdRef.value = targetUserId
  }
  
  if (!viewedUserId.value) {
    ElMessage.error('无效的用户信息')
    router.back()
    return
  }
  loadingUser.value = true
  try {
    // 先尝试从全局批量查询缓存获取
    const cachedUser = globalUserBatchLoader.getUser(viewedUserId.value)
    if (cachedUser) {
      user.value = cachedUser
      isFollowing.value = !!cachedUser.isFollowing
      loadingUser.value = false
      return
    }
    
    // 缓存中没有，添加到批量查询队列
    globalUserBatchLoader.addUsers([viewedUserId.value])
    await globalUserBatchLoader.loadBatch() // 立即触发批量查询
    
    const loadedUser = globalUserBatchLoader.getUser(viewedUserId.value)
    if (loadedUser) {
      user.value = loadedUser
      isFollowing.value = !!loadedUser.isFollowing
    } else {
      // 如果批量查询失败，回退到单独查询
      const response = await getUserById(viewedUserId.value)
      const payload = (response.data as any)?.data ?? response.data
      user.value = payload
      isFollowing.value = !!payload?.isFollowing
    }
  } catch {
    ElMessage.error('加载用户信息失败')
  } finally {
    loadingUser.value = false
  }
}

const loadContents = async () => {
  loadingContent.value = true
  try {
    const filters = buildQueryParams()
    
    if (isFavoriteMode.value) {
      // 加载自己的收藏内容
      const response = await getFavoriteContents(currentPage.value, pageSize.value, filters)
      const resData: any = (response as any)?.data ?? response
      const payload: any = resData?.data ?? resData
      
      const rawList = payload?.list ?? payload?.records ?? []
      // ES 高亮使用 <mark> 标签，直接透传，不再替换为 span
      contents.value = rawList
      total.value = payload?.total ?? 0

      // 批量加载点赞和收藏状态/数量
      if (userStore.isLoggedIn && contents.value.length > 0) {
        await loadContentStatus()
      } else {
        favoriteStatus.value = {}
        favoriteCounts.value = {}
        likeStatus.value = {}
      }
    } else if (isLikeMode.value) {
      // 加载自己的点赞内容
      const response = await getLikeContents(currentPage.value, pageSize.value, filters)
      const resData: any = (response as any)?.data ?? response
      const payload: any = resData?.data ?? resData
      
      const rawList = payload?.list ?? payload?.records ?? []
      contents.value = rawList
      total.value = payload?.total ?? 0

      // 批量加载点赞和收藏状态/数量
      if (userStore.isLoggedIn && contents.value.length > 0) {
        await loadContentStatus()
      } else {
        favoriteStatus.value = {}
        favoriteCounts.value = {}
        likeStatus.value = {}
      }
    } else if (isUserFavoriteMode.value) {
      // 加载指定用户的收藏内容
      if (!viewedUserId.value) return
      const response = await getUserFavoriteContents(viewedUserId.value, currentPage.value, pageSize.value, filters)
      const resData: any = (response as any)?.data ?? response
      const payload: any = resData?.data ?? resData
      
      const rawList = payload?.list ?? payload?.records ?? []
      contents.value = rawList
      total.value = payload?.total ?? 0

      if (userStore.isLoggedIn && contents.value.length > 0) {
        await loadContentStatus()
      } else {
        favoriteStatus.value = {}
        favoriteCounts.value = {}
        likeStatus.value = {}
      }
    } else if (isUserLikeMode.value) {
      // 加载指定用户的点赞内容
      if (!viewedUserId.value) return
      const response = await getUserLikeContents(viewedUserId.value, currentPage.value, pageSize.value, filters)
      const resData: any = (response as any)?.data ?? response
      const payload: any = resData?.data ?? resData
      
      const rawList = payload?.list ?? payload?.records ?? []
      contents.value = rawList
      total.value = payload?.total ?? 0

      if (userStore.isLoggedIn && contents.value.length > 0) {
        await loadContentStatus()
      } else {
        favoriteStatus.value = {}
        favoriteCounts.value = {}
        likeStatus.value = {}
      }
    } else {
      // 加载用户内容
      if (!viewedUserId.value) return

      const response = await getUserContentList(
        viewedUserId.value,
        currentPage.value,
        pageSize.value,
        filters
      )
      const resData: any = (response as any)?.data ?? response
      const payload: any = resData?.data ?? resData

      contents.value = payload?.list ?? payload?.records ?? []
      // 取 PageInfo 的 total（data.total）
      total.value = payload?.total ?? 0

      // 批量加载点赞和收藏状态/数量
      if (userStore.isLoggedIn && contents.value.length > 0) {
        await loadContentStatus()
      } else {
        favoriteStatus.value = {}
        favoriteCounts.value = {}
        likeStatus.value = {}
      }
    }
  } catch {
    let errorMsg = '加载内容失败'
    if (isFavoriteMode.value) {
      errorMsg = '加载收藏内容失败'
    } else if (isLikeMode.value) {
      errorMsg = '加载点赞内容失败'
    }
    ElMessage.error(errorMsg)
  } finally {
    loadingContent.value = false
  }
}

const buildQueryParams = () => {
  const params: Record<string, any> = {}

  if (searchKeyword.value) {
    params.keyword = searchKeyword.value
  }

  if (filterType.value) {
    params.type = filterType.value
  }

  if (dateRange.value && dateRange.value.length === 2) {
    params.startDate = dateRange.value[0].toISOString().split('T')[0]
    params.endDate = dateRange.value[1].toISOString().split('T')[0]
  }

  if (sortBy.value) {
    const [field, order] = sortBy.value.split('_')
    params.sortBy = field
    params.sortOrder = order.toUpperCase()
  }

  return params
}

// 清空输入框时触发搜索
const handleClear = () => {
  currentPage.value = 1
  loadContents()
}

const handleFilterChange = () => {
  currentPage.value = 1
  loadContents()
}

// 点击搜索按钮或按 Enter 键时触发搜索
const confirmSearch = () => {
  currentPage.value = 1
  loadContents()
}

const handleSizeChange = (size: number) => {
  pageSize.value = size
  currentPage.value = 1
  loadContents()
}

// 关注逻辑现在由 FollowBadge 组件统一处理，这里的旧逻辑已不再使用

const getEmptyDescription = () => {
  if (isUserLikeMode.value) return '该用户还没有喜欢的内容'
  if (isUserFavoriteMode.value) return '该用户还没有收藏的内容'
  if (isLikeMode.value) return '暂无点赞内容'
  if (isFavoriteMode.value) return '暂无收藏内容'
  return '暂无发布内容'
}

const formatTime = (time: string) => {
  const date = new Date(time)
  return date.toLocaleString('zh-CN')
}

const goToAuthorProfile = (userId: number) => {
  if (userId) {
    router.push(`/user/${userId}`)
  }
}

// 跳转到消息模块并选中当前用户的会话
const goToPrivateMessages = () => {
  if (!viewedUserId.value || isSelf.value) return
  router.push({ name: 'Messages', query: { userId: viewedUserId.value } })
}

// 取消收藏
const handleUnfavorite = async (contentId: number) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  unfavoriteLoading.value[contentId] = true
  try {
    await removeFavorite(contentId)
    ElMessage.success('已取消收藏')
    
    // 从列表中移除该项
    const index = contents.value.findIndex(item => item.id === contentId)
    if (index > -1) {
      contents.value.splice(index, 1)
      total.value = Math.max(0, total.value - 1)
      
      // 如果当前页没有内容了，且不是第一页，则跳转到上一页
      if (contents.value.length === 0 && currentPage.value > 1) {
        currentPage.value -= 1
        loadContents()
      }
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '取消收藏失败')
  } finally {
    unfavoriteLoading.value[contentId] = false
  }
}

// 取消点赞
const handleUnlike = async (contentId: number) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  unlikeLoading.value[contentId] = true
  try {
    await removeLike(contentId)
    ElMessage.success('已取消点赞')
    
    // 更新点赞状态
    likeStatus.value[contentId] = false
    // 更新本地 likeCount
    const content = contents.value.find(c => c.id === contentId)
    if (content) {
      content.likeCount = Math.max(0, (content.likeCount || 0) - 1)
    }
    
    // 从列表中移除该项
    const index = contents.value.findIndex(item => item.id === contentId)
    if (index > -1) {
      contents.value.splice(index, 1)
      total.value = Math.max(0, total.value - 1)
      
      // 如果当前页没有内容了，且不是第一页，则跳转到上一页
      if (contents.value.length === 0 && currentPage.value > 1) {
        currentPage.value -= 1
        loadContents()
      }
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '取消点赞失败')
  } finally {
    unlikeLoading.value[contentId] = false
  }
}

// 切换收藏状态
const toggleFavorite = async (contentId: number) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  const isFavorited = favoriteStatus.value[contentId]
  
  try {
    if (isFavorited) {
      await removeFavorite(contentId)
      favoriteStatus.value[contentId] = false
      favoriteCounts.value[contentId] = (favoriteCounts.value[contentId] || 1) - 1
      ElMessage.success('已取消收藏')
    } else {
      await addFavorite(contentId)
      favoriteStatus.value[contentId] = true
      favoriteCounts.value[contentId] = (favoriteCounts.value[contentId] || 0) + 1
      ElMessage.success('收藏成功')
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '操作失败')
  }
}

// 切换点赞状态
const toggleLike = async (contentId: number) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  const isLiked = likeStatus.value[contentId]
  const content = contents.value.find(c => c.id === contentId)
  if (!content) return
  
  try {
    if (isLiked) {
      await removeLike(contentId)
      likeStatus.value[contentId] = false
      // 更新本地 likeCount
      content.likeCount = Math.max(0, (content.likeCount || 0) - 1)
      ElMessage.success('已取消点赞')
    } else {
      await addLike(contentId)
      likeStatus.value[contentId] = true
      // 更新本地 likeCount
      content.likeCount = (content.likeCount || 0) + 1
      ElMessage.success('点赞成功')
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '操作失败')
  }
}

// 加载内容状态（收藏和点赞）
const loadContentStatus = async () => {
  if (contents.value.length === 0) return
  
  try {
    const contentIds = contents.value.map(content => content.id)
    const response = await batchGetContentStatus(contentIds)
    const data = (response.data as any)?.data ?? response.data
    
    // 更新收藏状态
    if (data.favoriteStatus) {
      Object.assign(favoriteStatus.value, data.favoriteStatus)
    }
    
    // 更新点赞状态
    if (data.likeStatus) {
      Object.assign(likeStatus.value, data.likeStatus)
    }
    
    // 更新收藏数量
    if (data.favoriteCounts) {
      Object.assign(favoriteCounts.value, data.favoriteCounts)
    }
  } catch (error) {
    console.error('加载内容状态失败:', error)
    // 失败时设置默认值
    contents.value.forEach(content => {
      if (!(content.id in favoriteStatus.value)) {
        favoriteStatus.value[content.id] = false
      }
      if (!(content.id in likeStatus.value)) {
        likeStatus.value[content.id] = false
      }
      if (!(content.id in favoriteCounts.value)) {
        favoriteCounts.value[content.id] = 0
      }
    })
  }
}

const formatDate = (time?: string) => {
  if (!time) return '--'
  const date = new Date(time)
  return date.toLocaleDateString('zh-CN')
}
const triggerPaginationBounce = () => {
  paginationBounce.value = false
  window.requestAnimationFrame(() => {
    paginationBounce.value = true
    if (paginationPanelBounceTimer.value !== undefined) {
      window.clearTimeout(paginationPanelBounceTimer.value)
    }
    paginationPanelBounceTimer.value = window.setTimeout(() => {
      paginationBounce.value = false
    }, 300)
  })
}


const getWordAge = (time?: string) => {
  if (!time) return '--'
  const start = new Date(time).getTime()
  if (Number.isNaN(start)) return '--'
  const now = Date.now()
  const diff = Math.max(0, now - start)
  const dayMs = 1000 * 60 * 60 * 24
  const totalDays = Math.max(1, Math.ceil(diff / dayMs))

  let remaining = totalDays
  const years = Math.floor(remaining / 365)
  remaining -= years * 365
  const months = Math.floor(remaining / 30)
  remaining -= months * 30
  const days = remaining

  const parts: string[] = []
  if (years > 0) parts.push(`${years}年`)
  if (months > 0) parts.push(`${months}月`)
  if (days > 0 || parts.length === 0) {
    parts.push(`${Math.max(1, days)}天`)
  }
  return parts.join('')
}

// 加载统计数据
const loadStatistics = async () => {
  if (!viewedUserId.value) return
  
  loadingStatistics.value = true
  try {
    const response = await getUserStatistics(viewedUserId.value)
    const payload = (response.data as any)?.data ?? response.data
    statistics.value = payload
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '加载统计数据失败')
  } finally {
    loadingStatistics.value = false
  }
}

// 刷新统计数据
const refreshStatistics = async () => {
  if (!viewedUserId.value) return
  
  refreshingStatistics.value = true
  try {
    const response = await refreshUserStatistics(viewedUserId.value)
    const payload = (response.data as any)?.data ?? response.data
    statistics.value = payload
    ElMessage.success('统计数据已刷新')
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '刷新统计数据失败')
  } finally {
    refreshingStatistics.value = false
  }
}

// 格式化数字（大于1000显示K）
const formatNumber = (num: number): string => {
  if (num >= 1000000) {
    return (num / 1000000).toFixed(1) + 'M'
  } else if (num >= 1000) {
    return (num / 1000).toFixed(1) + 'K'
  }
  return num.toString()
}

watch(
  () => viewedUserId.value,
  () => {
    currentPage.value = 1
    loadUser()
    if (isStatisticsMode.value) {
      loadStatistics()
    } else {
      loadContents()
    }
  },
  { immediate: true }
)

watch(
  () => isStatisticsMode.value,
  (newVal) => {
    if (newVal && viewedUserId.value) {
      loadStatistics()
    }
  }
)

watch(
  () => route.query.mode,
  () => {
    if (!isStatisticsMode.value && viewedUserId.value) {
      currentPage.value = 1
      loadContents()
    }
  }
)

// 监听内容列表变化，加载状态
const handleGlobalWheel = () => {
  triggerPaginationBounce()
}

onMounted(async () => {
  if (!userStore.user) {
    await userStore.fetchUserInfo().catch(() => null)
  }
  window.addEventListener('wheel', handleGlobalWheel, { passive: true })
  
  // 如果是统计模式，加载统计数据
  if (isStatisticsMode.value && viewedUserId.value) {
    loadStatistics()
  }
})

onBeforeUnmount(() => {
  if (paginationPanelBounceTimer.value !== undefined) {
    window.clearTimeout(paginationPanelBounceTimer.value)
  }
  window.removeEventListener('wheel', handleGlobalWheel)
})
</script>

<style scoped lang="scss">
.user-center {
  min-height: 100vh;
  background: radial-gradient(circle at top, #1d4ed8 0, #020617 55%);
  /* 背景固定，不随内容滚动；内容在其上滑动 */
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-attachment: fixed;
  position: relative;
  
  /* 确保所有模块浮于背景之上 */
  &::before {
    content: '';
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 0;
    pointer-events: none;
  }
  
  > * {
    position: relative;
    z-index: 1;
  }
}

.header {
  background: linear-gradient(135deg, rgba(15, 23, 42, 0.9), rgba(30, 64, 175, 0.92));
  backdrop-filter: blur(14px);
  border-bottom: 1px solid rgba(59, 130, 246, 0.35);
  position: sticky;
  top: 0;
  z-index: 5;
  padding: 12px 0;
  height: 88px;
  line-height: 1;

  .header-content {
    max-width: 1200px;
    margin: 0 auto;
    padding: 0 24px;
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .header-left {
    display: flex;
    align-items: center;
    gap: 16px;

    h2 {
      margin: 0;
      font-size: 22px;
      font-weight: 600;
      color: #e5e7eb;
    }
  }

  .back-btn {
    font-size: 14px;
    color: #e5e7eb;
    border-radius: 999px;
    padding: 6px 14px;
    border: 1px solid rgba(148, 163, 184, 0.6);
    background: rgba(15, 23, 42, 0.9);
    box-shadow: 0 6px 18px rgba(15, 23, 42, 0.4);

    &:hover {
      background: rgba(30, 64, 175, 0.95);
      color: #f9fafb;
    }
  }
}

.main-content {
  padding: 40px 0 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.profile-wrapper {
  width: min(1080px, 100%);
  background: rgba(15, 23, 42, 0.96);
  border-radius: 20px;
  box-shadow: 0 18px 50px rgba(15, 23, 42, 0.65);
  overflow: hidden;
  margin-bottom: 32px;
  position: relative;

  .cover {
    height: 200px;
    background: linear-gradient(120deg, #0ea5e9, #2563eb);
  }
}

.profile-info {
  width: 100%;
  padding: 0 32px 36px;
  margin-top: -60px;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.profile-main {
  display: flex;
  gap: 24px;
  align-items: flex-start;
}

.avatar-area {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  transform: translateY(-28px);
}

.avatar-border {
  border: 6px solid #020617;
  box-shadow: 0 10px 26px rgba(15, 23, 42, 0.7);
}

.self-badge {
  border-radius: 999px;
  letter-spacing: 1px;
}

.info-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 20px;

  .info-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    gap: 16px;
  }

  .nickname {
    font-size: 28px;
    font-weight: 600;
    color: #f9fafb;
  }

  .username {
    color: #9ca3af;
    font-size: 14px;
    margin-top: 6px;
  }
}

.bio {
  margin: 0;
  color: #cbd5f5;
  line-height: 1.8;
  font-size: 15px;
}

.follow-btn {
  min-width: 100px;
  padding: 8px 16px;
  font-size: 13px;
  border-radius: 6px;
  font-weight: 500;
  transition: all 0.2s;
  
  &:not(.is-following) {
    background: rgba(33, 150, 243, 0.1);
    border: 1px solid rgba(33, 150, 243, 0.2);
    color: rgba(33, 150, 243, 0.8);
    
    &:hover {
      background: rgba(33, 150, 243, 0.15);
      border-color: rgba(33, 150, 243, 0.3);
      color: rgba(33, 150, 243, 0.9);
    }
  }
  
  &.is-following {
    background: rgba(158, 158, 158, 0.1);
    border: 1px solid rgba(158, 158, 158, 0.2);
    color: rgba(97, 97, 97, 0.7);
    
    &:hover {
      background: rgba(158, 158, 158, 0.15);
      border-color: rgba(158, 158, 158, 0.3);
      color: rgba(97, 97, 97, 0.85);
    }
  }
}

.edit-floating-btn {
  position: absolute;
  top: 26px;
  right: 36px;
  border-radius: 999px;
  padding: 8px 20px;
  border: 1px solid #ffd4d4;
  color: #d32f2f;
  background: #fff;
  box-shadow: 0 12px 28px rgba(0, 0, 0, 0.12);

  &:hover {
    background: #fff5f5;
    color: #b71c1c;
  }
}

.action-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pm-btn {
  border-radius: 999px;
}

.meta-grid {
  display: flex;
  gap: 12px;
  padding-top: 14px;
  margin-top: 6px;
  border-top: 1px dashed #f0f0f0;
  justify-content: center;
  flex-wrap: nowrap;
  max-width: 760px;
  margin-left: auto;
  margin-right: auto;
}

.meta-item {
  flex: 0 0 170px;
  max-width: 170px;
  background: rgba(15, 23, 42, 0.9);
  border-radius: 16px;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
  border: 1px solid rgba(96, 165, 250, 0.4);

  .label {
    font-size: 12px;
    color: #93c5fd;
    letter-spacing: 1px;
  }

  .value {
    font-size: 13px;
    color: #e5e7eb;
    word-break: break-all;
  }
}

.content-wrapper {
  width: min(1080px, 100%);
}

.content-tabs-nav {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  background: rgba(15, 23, 42, 0.96);
  border-radius: 16px;
  box-shadow: 0 12px 36px rgba(15, 23, 42, 0.7);
  border: 1px solid rgba(59, 130, 246, 0.35);
}

.statistics-section {
  background: rgba(15, 23, 42, 0.96);
  border-radius: 20px;
  padding: 32px;
  margin-bottom: 24px;
  box-shadow: 0 18px 50px rgba(15, 23, 42, 0.8);
  border: 1px solid rgba(59, 130, 246, 0.4);
  
  .statistics-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    margin-bottom: 32px;
    
    h3 {
      margin: 0;
      font-size: 24px;
      font-weight: 600;
      color: #e5e7eb;
    }
  }
  
  .statistics-grid {
    display: grid;
    grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
    gap: 24px;
    
    .stat-card {
      background: radial-gradient(circle at top left, rgba(59, 130, 246, 0.25) 0%, rgba(15, 23, 42, 0.98) 55%);
      border-radius: 16px;
      padding: 24px;
      display: flex;
      align-items: center;
      gap: 20px;
      box-shadow: 0 8px 24px rgba(0, 0, 0, 0.06);
      border: 1px solid rgba(255, 255, 255, 0.5);
      transition: all 0.3s ease;
      
      &:hover {
        transform: translateY(-4px);
        box-shadow: 0 12px 32px rgba(0, 0, 0, 0.1);
      }
      
      .stat-icon {
        width: 64px;
        height: 64px;
        border-radius: 16px;
        display: flex;
        align-items: center;
        justify-content: center;
        color: #fff;
        font-size: 28px;
        flex-shrink: 0;
        box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
      }
      
      .stat-content {
        flex: 1;
        
        .stat-value {
          font-size: 32px;
          font-weight: 700;
        color: #e5e7eb;
          line-height: 1.2;
          margin-bottom: 8px;
        }
        
        .stat-label {
          font-size: 14px;
          color: #9ca3af;
          font-weight: 500;
        }
      }
    }
  }
}

.search-filter-section {
  background: rgba(15, 23, 42, 0.96);
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 24px;
  box-shadow: 0 12px 36px rgba(15, 23, 42, 0.7);
  border: 1px solid rgba(59, 130, 246, 0.4);

  .search-box {
    margin-bottom: 20px;

    :deep(.el-input) {
      font-size: 14px;

      .el-input__wrapper {
        border-radius: 8px;
        border: 1px solid rgba(59, 130, 246, 0.5);
        box-shadow: none;

        &:hover {
          border-color: rgba(59, 130, 246, 0.9);
        }

        &.is-focus {
          border-color: #2563eb;
          box-shadow: 0 0 0 1px rgba(37, 99, 235, 0.3) inset;
        }
      }

      .el-input__prefix .el-icon {
        color: #60a5fa;
      }
    }

    .confirm-btn {
      background-color: #2563eb;
      border-color: #2563eb;
      color: #fff;

      &:hover,
      &:focus {
        background-color: #1d4ed8;
        border-color: #1d4ed8;
      }
    }
  }

  .filter-controls {
    display: flex;
    gap: 12px;
    flex-wrap: wrap;

    :deep(.el-select .el-input__wrapper),
    :deep(.el-date-editor.el-input__wrapper),
    :deep(.el-date-editor .el-input__wrapper) {
      border-radius: 8px;
      border: 1px solid rgba(59, 130, 246, 0.5);
      box-shadow: none;

      &:hover {
        border-color: rgba(59, 130, 246, 0.9);
      }

      &.is-focus,
      &.is-active {
        border-color: #2563eb;
        box-shadow: 0 0 0 1px rgba(37, 99, 235, 0.3) inset;
      }
    }

    :deep(.el-select),
    :deep(.el-date-editor) {
      flex: 1;
      min-width: 150px;
    }
  }
}

.content-tabs-nav {
  display: flex;
  gap: 12px;
  margin-bottom: 20px;
  padding: 16px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.05);
  border: 2px solid #FCE4E4;
}

.content-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
  padding-bottom: 160px;
}

.content-card {
  position: relative;
  
  .content-header {
    display: flex;
    justify-content: space-between;
    align-items: flex-start;
    margin-bottom: 12px;
    
    .content-author {
      display: flex;
      align-items: center;
      gap: 12px;
      flex: 1;
      
      .author-avatar {
        cursor: pointer;
        flex-shrink: 0;
        transition: transform 0.2s;
        
        &:hover {
          transform: scale(1.05);
        }
      }
      
      .content-author-info {
        cursor: pointer;
        min-width: 0;
        
        // 用户名保持黑/白，不使用强调色，hover 只做轻微透明度变化
        .nickname:hover,
        .username:hover {
          opacity: 0.9;
        }
      }
    }

    .content-author-info {
      display: flex;
      flex-direction: column;
      gap: 4px;

      .name-row {
        display: flex;
        align-items: center;
        gap: 8px;
      }
    }

    .content-actions {
      display: flex;
      align-items: center;
      gap: 12px;
      flex-shrink: 0;
    }

    .content-time {
      font-size: 12px;
      color: #757575;
    }
  }
  
  border-radius: 16px;
  border: none;
  background: #fff;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.05);

  .content-time {
    color: #9e9e9e;
    font-size: 12px;
  }

  .content-text {
    margin: 12px 0;
    color: #212121;
    line-height: 1.8;
    white-space: pre-wrap;
    
    // ES 高亮 mark 标签样式（蓝白系）
    :deep(mark) {
      background: rgba(96, 165, 250, 0.18);
      color: #1d4ed8;
      font-weight: 600;
      padding: 1px 3px;
      border-radius: 3px;
    }
  }

  .content-footer {
    display: flex;
    gap: 24px;
    color: #9e9e9e;

    .stat-item {
      display: flex;
      align-items: center;
      gap: 6px;
    }

    .like-item {
      cursor: pointer;
      transition: all 0.3s ease;
      user-select: none;
      color: #757575;

      .el-icon {
        color: #757575;
      }

      &:hover {
        color: #D32F2F;
        transform: scale(1.1);
        
        .el-icon {
          color: #D32F2F;
        }
      }

      &.is-liked {
        color: #D32F2F;
        
        .el-icon {
          color: #D32F2F;
        }
      }
    }

    .favorite-item {
      cursor: pointer;
      transition: all 0.3s ease;
      user-select: none;
      color: #757575;

      .el-icon {
        color: #757575;
      }

      &:hover {
        color: #D32F2F;
        transform: scale(1.1);
        
        .el-icon {
          color: #D32F2F;
        }
      }

      &.is-favorited {
        color: #D32F2F;
        
        .el-icon {
          color: #D32F2F;
        }
      }
    }
  }
}

.pagination {
  position: fixed;
  left: 50%;
  bottom: 24px;
  transform: translateX(-50%);
  margin-top: 0;
  align-self: center;
  z-index: 60;
  padding: 10px 22px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.15);
  border: 1px solid rgba(255, 255, 255, 0.25);
  box-shadow: 
    0 8px 32px rgba(0, 0, 0, 0.1),
    inset 0 1px 0 rgba(255, 255, 255, 0.6),
    inset 0 -1px 0 rgba(255, 255, 255, 0.15);
  backdrop-filter: blur(24px) saturate(200%);
  -webkit-backdrop-filter: blur(24px) saturate(200%);
  pointer-events: auto;
  transition: transform 0.3s ease, box-shadow 0.3s ease, background 0.3s ease;
  display: inline-flex;
  justify-content: center;
  align-items: center;

  &:hover {
    background: rgba(255, 255, 255, 0.22);
    border-color: rgba(255, 255, 255, 0.35);
  }

  &.pagination-bounce {
    transform: translate(-50%, -8px);
    box-shadow: 
      0 12px 40px rgba(0, 0, 0, 0.12),
      inset 0 1px 0 rgba(255, 255, 255, 0.7),
      inset 0 -1px 0 rgba(255, 255, 255, 0.25);
  }

  /* 每页条数选择器 - 蒙版玻璃样式 */
  :deep(.el-pagination__sizes) {
    .el-select {
      .el-input__wrapper {
        background: rgba(255, 255, 255, 0.15);
        border: 1px solid rgba(255, 255, 255, 0.25);
        border-radius: 8px;
        box-shadow: 
          0 4px 16px rgba(0, 0, 0, 0.08),
          inset 0 1px 0 rgba(255, 255, 255, 0.5),
          inset 0 -1px 0 rgba(255, 255, 255, 0.1);
        backdrop-filter: blur(20px) saturate(180%);
        -webkit-backdrop-filter: blur(20px) saturate(180%);
        transition: all 0.3s ease;

        &:hover {
          background: rgba(255, 255, 255, 0.22);
          border-color: rgba(255, 255, 255, 0.35);
        }

        &.is-focus {
          background: rgba(255, 255, 255, 0.25);
          border-color: rgba(255, 255, 255, 0.4);
        }
      }

      .el-input__inner {
        color: rgba(0, 0, 0, 0.85);
      }
    }
  }

  /* 分页下拉菜单 - 蒙版玻璃样式 */
  :deep(.el-pagination__sizes .el-select__popper) {
    background: transparent !important;
    border: 1px solid rgba(255, 255, 255, 0.25) !important;
    border-radius: 8px !important;
    box-shadow: none !important;
    backdrop-filter: blur(24px) saturate(200%) !important;
    -webkit-backdrop-filter: blur(24px) saturate(200%) !important;
    padding: 4px 0 !important;

    .el-select-dropdown__item {
      background: transparent !important;
      color: rgba(0, 0, 0, 0.85) !important;
      transition: all 0.2s ease !important;

      &:hover {
        background: rgba(255, 255, 255, 0.2) !important;
        color: rgba(0, 0, 0, 0.95) !important;
      }

      &.selected {
        background: rgba(255, 255, 255, 0.25) !important;
        color: rgba(229, 57, 53, 0.9) !important;
        font-weight: 500 !important;
      }
    }
  }

  /* 前后翻页按钮 - 蒙版玻璃样式 */
  :deep(.btn-prev),
  :deep(.btn-next) {
    background: rgba(255, 255, 255, 0.15);
    border: 1px solid rgba(255, 255, 255, 0.25);
    border-radius: 8px;
    box-shadow: 
      0 4px 16px rgba(0, 0, 0, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.5),
      inset 0 -1px 0 rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(20px) saturate(180%);
    -webkit-backdrop-filter: blur(20px) saturate(180%);
    color: rgba(0, 0, 0, 0.85);
    transition: all 0.3s ease;

    &:hover:not(.disabled) {
      background: rgba(255, 255, 255, 0.25);
      border-color: rgba(255, 255, 255, 0.4);
      color: rgba(0, 0, 0, 0.95);
      transform: translateY(-1px);
    }

    &:active:not(.disabled) {
      transform: translateY(0);
    }

    &.disabled {
      background: rgba(255, 255, 255, 0.08) !important;
      border-color: rgba(255, 255, 255, 0.15) !important;
      color: rgba(0, 0, 0, 0.25) !important;
      cursor: not-allowed !important;
      opacity: 0.5;
      box-shadow: 
        0 2px 8px rgba(0, 0, 0, 0.05),
        inset 0 1px 0 rgba(255, 255, 255, 0.2),
        inset 0 -1px 0 rgba(255, 255, 255, 0.05) !important;
      backdrop-filter: blur(10px) saturate(100%) !important;
      -webkit-backdrop-filter: blur(10px) saturate(100%) !important;
      pointer-events: none;
    }
  }

  /* 页码按钮 - 蒙版玻璃样式 */
  :deep(.el-pager li) {
    background: rgba(255, 255, 255, 0.15) !important;
    border: 1px solid rgba(255, 255, 255, 0.25) !important;
    border-radius: 8px;
    box-shadow: 
      0 4px 16px rgba(0, 0, 0, 0.08),
      inset 0 1px 0 rgba(255, 255, 255, 0.5),
      inset 0 -1px 0 rgba(255, 255, 255, 0.1) !important;
    backdrop-filter: blur(20px) saturate(180%);
    -webkit-backdrop-filter: blur(20px) saturate(180%);
    color: rgba(0, 0, 0, 0.85) !important;
    transition: all 0.3s ease !important;
    min-width: 32px;
    height: 32px;
    line-height: 32px;

    &:hover {
      background: rgba(255, 255, 255, 0.25) !important;
      border-color: rgba(255, 255, 255, 0.4) !important;
      color: rgba(0, 0, 0, 0.95) !important;
      transform: translateY(-1px);
    }

    &.active {
      background: rgba(255, 245, 245, 0.4) !important; /* 不太显眼的淡红色背景 */
      border-color: rgba(229, 57, 53, 0.3) !important; /* 淡红色边框 */
      color: #E53935 !important; /* 红色数字 */
      font-weight: 700 !important;
      box-shadow: 
        0 4px 16px rgba(229, 57, 53, 0.15),
        inset 0 1px 0 rgba(255, 255, 255, 0.6),
        inset 0 -1px 0 rgba(255, 255, 255, 0.1) !important;
    }
  }
}

@media (max-width: 768px) {
  .profile-info {
    flex-direction: column;
    align-items: center;
    text-align: center;
  }

  .info-header {
    flex-direction: column;
    align-items: center !important;
  }

  .follow-btn {
    width: 100%;
  }
}
</style>

