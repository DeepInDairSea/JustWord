<template>
  <div class="explore-page">
    <div class="explore-layout">
      <div class="content-section">
        <div class="page-header">
          <h2>发现 · 热门内容</h2>
        </div>
        
        <div class="content-list" v-loading="loading">
          <ContentCard
            v-for="c in hotList"
            :key="c.id"
            :content="c"
            :is-liked="likeStatus[c.id]"
            :is-favorited="favoriteStatus[c.id]"
            :favorite-count="favoriteCounts[c.id] || 0"
            :show-interaction="userStore.isLoggedIn"
            @view-detail="viewDetail"
            @toggle-like="toggleLike"
            @toggle-favorite="toggleFavorite"
          />
          <el-empty v-if="hotList.length === 0 && !loading" description="暂无热门内容" />
        </div>
      </div>
      
      <div class="right-sidebar">
        <TrendingAuthorsPanel :authors="trendingAuthors" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import ContentCard from '@/components/ContentCard.vue'
import TrendingAuthorsPanel from '@/components/TrendingAuthorsPanel.vue'
import { getContentList } from '@/api/content'
import { addFavorite, removeFavorite } from '@/api/favorite'
import { addLike, removeLike } from '@/api/like'
import { batchGetContentStatus } from '@/api/contentStatus'
import { useUserStore } from '@/stores/user'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { usePageCache } from '@/composables/usePageCache'
import type { Content } from '@/types/content'

const router = useRouter()
const userStore = useUserStore()
const hotList = ref<Content[]>([])
const loading = ref(false)
const pageCache = usePageCache<Content[]>('explore-content')

const favoriteStatus = ref<Record<number, boolean>>({})
const favoriteCounts = ref<Record<number, number>>({})
const likeStatus = ref<Record<number, boolean>>({})

const trendingAuthors = computed(() => {
  const map = new Map<string, { userId?: number; avatar?: string; nickname?: string; count: number; likes: number }>()
  
  for (const c of hotList.value) {
    const userId = c.userId
    if (!userId) continue
    
    const profile = globalUserBatchLoader.getUser(userId)
    const nickname = profile?.nickname || (c as any).nickname || '匿名'
    const key = userId.toString()
    
    const item = map.get(key) || { 
      userId, 
      avatar: profile?.avatar || (c as any).avatar, 
      nickname, 
      count: 0, 
      likes: 0 
    }
    item.count += 1
    item.likes += c.likeCount ?? 0
    item.avatar ||= profile?.avatar || (c as any).avatar
    map.set(key, item)
  }
  
  return Array.from(map.values())
    .sort((a, b) => b.likes - a.likes || b.count - a.count)
    .slice(0, 10)
})

const loadHotContent = async () => {
  loading.value = true
  try {
    const response = await getContentList(1, 50, {
      sortBy: 'viewCount',
      sortOrder: 'DESC'
    })
    const data = (response.data as any).data
    const rawList = data?.records ?? data?.list ?? []
    hotList.value = rawList
    globalUserBatchLoader.addUsers(rawList.map((c: any) => c.userId).filter((id: number) => !!id))
    
    // 加载内容状态
    if (userStore.isLoggedIn && hotList.value.length > 0) {
      await loadContentStatus()
    }
  } catch (error) {
    ElMessage.error('加载热门内容失败')
  } finally {
    loading.value = false
  }
}

const loadContentStatus = async () => {
  if (!userStore.isLoggedIn || hotList.value.length === 0) {
    favoriteStatus.value = {}
    favoriteCounts.value = {}
    likeStatus.value = {}
    return
  }

  const contentIds = hotList.value.map((content) => content.id)
  try {
    const response = await batchGetContentStatus(contentIds)
    const data = (response.data as any)?.data
    favoriteStatus.value = data.favoriteStatus || {}
    favoriteCounts.value = data.favoriteCounts || {}
    likeStatus.value = data.likeStatus || {}
  } catch (error) {
    console.error('批量加载内容状态失败:', error)
    favoriteStatus.value = {}
    favoriteCounts.value = {}
    likeStatus.value = {}
  }
}

const viewDetail = (id: number) => {
  router.push(`/content/${id}`)
}

const toggleLike = async (contentId: number) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  const isLiked = likeStatus.value[contentId]
  const content = hotList.value.find(c => c.id === contentId)
  if (!content) return
  
  try {
    if (isLiked) {
      await removeLike(contentId)
      likeStatus.value[contentId] = false
      content.likeCount = Math.max(0, (content.likeCount || 0) - 1)
      ElMessage.success('已取消点赞')
    } else {
      await addLike(contentId)
      likeStatus.value[contentId] = true
      content.likeCount = (content.likeCount || 0) + 1
      ElMessage.success('点赞成功')
    }
  } catch (error: any) {
    ElMessage.error(error?.response?.data?.message || '操作失败')
  }
}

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

onMounted(() => {
  // 尝试从缓存恢复
  const cached = pageCache.getCache()
  if (cached) {
    hotList.value = cached
    if (pageCache.hasNewContent()) {
      ElMessage.info({
        message: '有新内容，下拉刷新查看',
        duration: 3000,
        showClose: true
      })
    }
    // 恢复后也需要加载状态
    if (userStore.isLoggedIn) {
      loadContentStatus()
    }
  } else {
    loadHotContent()
  }
})

onBeforeUnmount(() => {
  // 保存到缓存
  pageCache.setCache(hotList.value)
})
</script>

<style scoped lang="scss">
.explore-page {
  background: var(--tw-bg);
  min-height: 100vh;
  padding: 24px 16px;
}

.explore-layout {
  max-width: 1200px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1fr 320px;
  gap: 24px;
  
  @media (max-width: 1024px) {
    grid-template-columns: 1fr;
    
    .right-sidebar {
      display: none;
    }
  }
}

.content-section {
  min-width: 0;
}

.page-header {
  margin-bottom: 24px;
  
  h2 {
    font-size: 24px;
    font-weight: 700;
    color: var(--tw-text);
  }
}

.content-list {
  display: flex;
  flex-direction: column;
}

.right-sidebar {
  min-width: 0;
  // 让热门作者榜与第一条内容流对齐
  padding-top: 24px; // 与 page-header 的 margin-bottom 对齐
}
</style>

