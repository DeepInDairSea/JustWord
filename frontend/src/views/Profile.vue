<template>
  <div class="profile-page">
    <!-- 页面标题 + 刷新按钮 -->
    <div class="page-title-bar">
      <h2>我的</h2>
      <el-button 
        class="refresh-btn" 
        :icon="Refresh" 
        circle 
        :loading="isRefreshing"
        @click="handleRefresh"
      />
        </div>

    <!-- 个人信息卡片 -->
    <el-card class="profile-header card-dark">
      <div class="profile-info">
        <el-avatar :src="userStore.user?.avatar" :size="80" />
        <div class="user-details">
          <h2>{{ userStore.user?.nickname || '未命名用户' }}</h2>
          <p class="username">@{{ userStore.user?.username }}</p>
        </div>
      </div>
    </el-card>

    <!-- 数据统计卡片 -->
    <el-card class="stats-card card-dark" v-loading="loadingStats">
      <h3>数据统计</h3>
      <div class="stats-grid">
        <div class="stat-item">
          <div class="stat-value">{{ stats.contentCount || 0 }}</div>
          <div class="stat-label">发布内容</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.likeCount || 0 }}</div>
          <div class="stat-label">获得点赞</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.viewCount || 0 }}</div>
          <div class="stat-label">总浏览量</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.favoriteCount || 0 }}</div>
          <div class="stat-label">被收藏数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.commentCount || 0 }}</div>
          <div class="stat-label">收到评论</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.myFavoriteCount || 0 }}</div>
          <div class="stat-label">我的收藏</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.myLikeCount || 0 }}</div>
          <div class="stat-label">我的点赞</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.followerCount || 0 }}</div>
          <div class="stat-label">粉丝数</div>
        </div>
        <div class="stat-item">
          <div class="stat-value">{{ stats.followingCount || 0 }}</div>
          <div class="stat-label">关注数</div>
        </div>
      </div>
    </el-card>

    <!-- Tab 切换 -->
    <el-tabs v-model="activeTab" class="content-tabs" @tab-change="handleTabChange">
      <el-tab-pane label="我的发布" name="myPosts">
        <div class="content-list" v-loading="loading">
          <ContentCard
            v-for="c in contentList"
            :key="c.id"
            :content="c"
            :is-liked="likeStatus[c.id]"
            :is-favorited="favoriteStatus[c.id]"
            :favorite-count="favoriteCounts[c.id] || 0"
            :show-interaction="true"
            @view-detail="viewDetail"
            @toggle-like="toggleLike"
            @toggle-favorite="toggleFavorite"
          />
          <el-empty v-if="contentList.length === 0 && !loading" description="还没有发布内容" />
        </div>
      </el-tab-pane>
              
      <el-tab-pane label="我的收藏" name="myFavorites">
        <div class="content-list" v-loading="loading">
          <ContentCard
            v-for="c in contentList"
            :key="c.id"
            :content="c"
            :is-liked="likeStatus[c.id]"
            :is-favorited="favoriteStatus[c.id]"
            :favorite-count="favoriteCounts[c.id] || 0"
            :show-interaction="true"
            @view-detail="viewDetail"
            @toggle-like="toggleLike"
            @toggle-favorite="toggleFavorite"
                />
          <el-empty v-if="contentList.length === 0 && !loading" description="还没有收藏内容" />
        </div>
      </el-tab-pane>

      <el-tab-pane label="我的点赞" name="myLikes">
        <div class="content-list" v-loading="loading">
          <ContentCard
            v-for="c in contentList"
            :key="c.id"
            :content="c"
            :is-liked="likeStatus[c.id]"
            :is-favorited="favoriteStatus[c.id]"
            :favorite-count="favoriteCounts[c.id] || 0"
            :show-interaction="true"
            @view-detail="viewDetail"
            @toggle-like="toggleLike"
            @toggle-favorite="toggleFavorite"
          />
          <el-empty v-if="contentList.length === 0 && !loading" description="还没有点赞内容" />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 分页 -->
    <el-pagination
      v-if="total > 0"
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="[10, 20, 30]"
      layout="total, sizes, prev, pager, next"
      @current-change="loadContent"
      @size-change="handleSizeChange"
      class="pagination"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import ContentCard from '@/components/ContentCard.vue'
import { getUserContentList } from '@/api/content'
import { addLike, removeLike, getLikeContents } from '@/api/like'
import { addFavorite, removeFavorite, getFavoriteContents } from '@/api/favorite'
import { batchGetContentStatus } from '@/api/contentStatus'
import { getUserStatistics } from '@/api/user'
import type { UserStatistics } from '@/api/user'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { useUserStore } from '@/stores/user'
import { usePageCache } from '@/composables/usePageCache'
import type { Content } from '@/types/content'

const router = useRouter()
const userStore = useUserStore()
const pageCache = usePageCache<{
  contentList: Content[]
  total: number
  currentPage: number
  activeTab: string
  stats: UserStatistics
}>('profile-content')

const activeTab = ref('myPosts')
const contentList = ref<Content[]>([])
const loading = ref(false)
const loadingStats = ref(false)
const isRefreshing = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const stats = ref<UserStatistics>({
  userId: 0,
  contentCount: 0,
  likeCount: 0,
  favoriteCount: 0,
  viewCount: 0,
  followerCount: 0,
  followingCount: 0,
  commentCount: 0,
  myFavoriteCount: 0,
  myLikeCount: 0
})

const likeStatus = ref<Record<number, boolean>>({})
const favoriteStatus = ref<Record<number, boolean>>({})
const favoriteCounts = ref<Record<number, number>>({})

const loadStats = async () => {
  if (!userStore.user?.id) return
  
  loadingStats.value = true
  try {
    const response = await getUserStatistics(userStore.user.id)
    const data = (response.data as any).data || response.data
    stats.value = data
  } catch (error) {
    console.error('加载统计数据失败:', error)
  } finally {
    loadingStats.value = false
  }
}

const loadContent = async () => {
  if (!userStore.user?.id) return
  
      loading.value = true
      try {
    let response
    
    if (activeTab.value === 'myPosts') {
      response = await getUserContentList(userStore.user.id, currentPage.value, pageSize.value)
    } else if (activeTab.value === 'myFavorites') {
      response = await getFavoriteContents(currentPage.value, pageSize.value)
    } else if (activeTab.value === 'myLikes') {
      response = await getLikeContents(currentPage.value, pageSize.value)
    }
    
    const data = (response.data as any).data
    const rawList = data?.records ?? data?.list ?? []
    contentList.value = rawList
    total.value = data?.total ?? 0
    
    globalUserBatchLoader.addUsers(rawList.map((c: any) => c.userId).filter((id: number) => !!id))
    
    if (rawList.length > 0) {
      await loadContentStatus()
    }
  } catch (error) {
    ElMessage.error('加载内容失败')
      } finally {
        loading.value = false
      }
    }

const loadContentStatus = async () => {
  const contentIds = contentList.value.map(c => c.id)
  try {
    const response = await batchGetContentStatus(contentIds)
    const data = (response.data as any).data
    likeStatus.value = data.likeStatus || {}
    favoriteStatus.value = data.favoriteStatus || {}
    favoriteCounts.value = data.favoriteCounts || {}
  } catch (error) {
    console.error('加载内容状态失败:', error)
  }
}

const handleTabChange = () => {
  currentPage.value = 1
  loadContent()
}

const handleSizeChange = (size: number) => {
  pageSize.value = size
  currentPage.value = 1
  loadContent()
}

const viewDetail = (id: number) => {
  router.push(`/content/${id}`)
}

const toggleLike = async (contentId: number) => {
  const isLiked = likeStatus.value[contentId]
  const content = contentList.value.find(c => c.id === contentId)
  if (!content) return
  
  try {
    if (isLiked) {
      await removeLike(contentId)
      likeStatus.value[contentId] = false
      content.likeCount = Math.max(0, (content.likeCount || 0) - 1)
    } else {
      await addLike(contentId)
      likeStatus.value[contentId] = true
      content.likeCount = (content.likeCount || 0) + 1
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '操作失败')
  }
}

const toggleFavorite = async (contentId: number) => {
  const isFavorited = favoriteStatus.value[contentId]
  
  try {
    if (isFavorited) {
      await removeFavorite(contentId)
      favoriteStatus.value[contentId] = false
      favoriteCounts.value[contentId] = (favoriteCounts.value[contentId] || 1) - 1
    } else {
      await addFavorite(contentId)
      favoriteStatus.value[contentId] = true
      favoriteCounts.value[contentId] = (favoriteCounts.value[contentId] || 0) + 1
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '操作失败')
  }
}

const handleRefresh = async () => {
  if (isRefreshing.value) return
  
  isRefreshing.value = true
  try {
    await loadStats()
    await loadContent()
    pageCache.clearHasNew()
    ElMessage.success(`${getTabLabel()}已刷新`)
  } finally {
    isRefreshing.value = false
  }
}

const getTabLabel = () => {
  const labels: Record<string, string> = {
    myPosts: '我的发布',
    myFavorites: '我的收藏',
    myLikes: '我的点赞'
  }
  return labels[activeTab.value] || '内容'
}

onMounted(() => {
  // 尝试从缓存恢复
  const cached = pageCache.getCache()
  if (cached) {
    contentList.value = cached.contentList
    total.value = cached.total
    currentPage.value = cached.currentPage
    activeTab.value = cached.activeTab
    stats.value = cached.stats
    
    if (pageCache.hasNewContent()) {
      ElMessage.info({
        message: '有新内容，点击刷新按钮查看',
        duration: 3000,
        showClose: true
      })
    }
  } else {
    loadStats()
    loadContent()
  }
})

onBeforeUnmount(() => {
  // 保存到缓存
  pageCache.setCache({
    contentList: contentList.value,
    total: total.value,
    currentPage: currentPage.value,
    activeTab: activeTab.value,
    stats: stats.value
  })
})
</script>

<style scoped lang="scss">
.profile-page {
  max-width: 800px;
  margin: 0 auto;
  padding: 24px 16px;
  background: var(--tw-bg);
  min-height: 100vh;
}

.profile-header {
  border: 1px solid var(--tw-border);
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 20px;
}

.profile-info {
    display: flex;
    align-items: center;
    gap: 20px;
    
  .user-details {
    flex: 1;
    
    h2 {
      margin: 0 0 8px;
      font-size: 24px;
      font-weight: 700;
      color: var(--tw-text);
    }
    
    .username {
      margin: 0;
      color: var(--tw-text-secondary);
      font-size: 14px;
    }
  }
}

.stats-card {
  border: 1px solid var(--tw-border);
  border-radius: 16px;
  padding: 24px;
  margin-bottom: 20px;
  
  h3 {
    margin: 0 0 20px;
    font-size: 18px;
      font-weight: 600;
    color: var(--tw-text);
  }
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px;
  
  .stat-item {
    text-align: center;
    padding: 16px;
    background: rgba(29, 155, 240, 0.1);
    border-radius: 12px;
    
    .stat-value {
      font-size: 28px;
      font-weight: 700;
      color: var(--tw-primary);
      margin-bottom: 4px;
}

    .stat-label {
      font-size: 13px;
      color: var(--tw-text-secondary);
    }
  }
}

.page-title-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  
  h2 {
    font-size: 24px;
    font-weight: 700;
    color: var(--tw-text);
    margin: 0;
  }
  
  .refresh-btn {
    color: var(--tw-text);
    border-color: var(--tw-border);
    
    &:hover {
      color: var(--tw-primary);
      border-color: var(--tw-primary);
    }
  }
}

.content-tabs {
  margin-bottom: 20px;
  
  :deep(.el-tabs__header) {
    background: var(--tw-bg-elevated);
    border: 1px solid var(--tw-border);
    border-radius: 16px;
    padding: 8px;
    margin-bottom: 20px;
  }
  
  :deep(.el-tabs__nav-wrap::after) {
    display: none;
  }
  
  :deep(.el-tabs__item) {
    color: var(--tw-text-secondary);
    
    &.is-active {
      color: var(--tw-primary);
  }
}
}

.content-list {
  display: flex;
  flex-direction: column;
  margin-bottom: 24px;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}
</style>
