<template>
  <div class="home" :style="{ backgroundImage: `url(${selectedBackground})` }">
    <el-container>
      <el-main class="main-content">
        <div class="page-container">
          <div class="page-layout">
            <div class="content-column" @wheel="handleContentWheel" @scroll="handleScroll" ref="contentColumnRef">
              <div class="content-list">
                <ContentCard
                  v-for="c in contentList"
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
                <el-empty v-if="contentList.length === 0 && !loading" description="暂无内容" />
              </div>
            </div>

            <div class="right-panel-wrapper" @wheel="handlePanelWheel">
              <div :class="['right-panel', { 'panel-bounce': panelBounce }]">
                <RightPanel ref="rightPanelRef" @search="handleSearch" @content-posted="handleContentPosted" />
              </div>
            </div>
          </div>
        </div>
      </el-main>
    </el-container>
    
    <!-- 分页组件 - 固定在页面底部 -->
    <el-pagination
      v-if="total > 0"
      v-model:current-page="currentPage"
      v-model:page-size="pageSize"
      :total="total"
      :page-sizes="pageSizeOptions"
      layout="total, sizes, prev, pager, next"
      @current-change="loadContent"
      @size-change="handleSizeChange"
      :class="['pagination', { 'pagination-bounce': paginationBounce } ]"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getContentList } from '@/api/content'
import { addFavorite, removeFavorite } from '@/api/favorite'
import { addLike, removeLike } from '@/api/like'
import { batchGetContentStatus } from '@/api/contentStatus'
import type { Content } from '@/types/content'

import RightPanel from '@/components/home/RightPanel.vue'
import ContentCard from '@/components/ContentCard.vue'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { usePageCache } from '@/composables/usePageCache'

type ApiSuccess<T> = {
  code: number
  data: T
  message?: string
}


const router = useRouter()
const userStore = useUserStore()
const pageCache = usePageCache<{
  contentList: Content[]
  total: number
  currentPage: number
}>('home-content')

const contentList = ref<Content[]>([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(10)
const pageSizeOptions = [5, 10, 20, 30]
const total = ref(0)
const panelBounce = ref(false)
const paginationBounce = ref(false)
let bounceTimer: number | undefined
let paginationBounceTimer: number | undefined

const rightPanelRef = ref<InstanceType<typeof RightPanel> | null>(null)
const contentColumnRef = ref<HTMLElement | null>(null)
const isRefreshing = ref(false)

const backgroundImages = [
  'https://d00.paixin.com/thumbs/1683844/23082334/staff_1024.jpg',
  'https://bpic.588ku.com/video_listen/588ku_pic/24/05/10/8e9c7670704dee84e3f4b80dd487b6f7_snapshot_t0.jpg'
]
const selectedBackground = ref(backgroundImages[Math.floor(Math.random() * backgroundImages.length)])

const favoriteStatus = ref<Record<number, boolean>>({})
const favoriteCounts = ref<Record<number, number>>({})
const likeStatus = ref<Record<number, boolean>>({})

let searchParams: Record<string, any> = {}

const loadContent = async () => {
  loading.value = true
  try {
    const response = await getContentList(currentPage.value, pageSize.value, searchParams)
    const payload = (response.data as unknown as ApiSuccess<any>).data
    const rawList = payload?.records ?? payload?.list ?? []
    globalUserBatchLoader.addUsers(rawList.map((c: any) => c.userId).filter((id: number) => !!id))
    // ES 搜索返回的高亮使用 <mark> 标签，直接透传给前端渲染
    contentList.value = rawList.map((content: any) => content)
    total.value = payload?.total ?? 0
    if (userStore.isLoggedIn && contentList.value.length > 0) {
      await loadContentStatus()
    }
  } catch (error) {
    ElMessage.error('加载内容失败')
  } finally {
    loading.value = false
  }
}

const loadContentStatus = async () => {
  if (!userStore.isLoggedIn || contentList.value.length === 0) {
    favoriteStatus.value = {}
    favoriteCounts.value = {}
    likeStatus.value = {}
    return
  }

  const contentIds = contentList.value.map((content) => content.id)
  try {
    const response = await batchGetContentStatus(contentIds)
    const data = (response.data as unknown as ApiSuccess<any>).data
    favoriteStatus.value = data.favoriteStatus || {}
    favoriteCounts.value = data.favoriteCounts || {}
    likeStatus.value = data.likeStatus || {}
  } catch (error) {
    console.error('批量加载内容状态失败:', error)
    ElMessage.error('加载内容状态失败')
    favoriteStatus.value = {}
    favoriteCounts.value = {}
    likeStatus.value = {}
  }
}

const handleSearch = (params: Record<string, any>) => {
  searchParams = params
  currentPage.value = 1
  loadContent()
}

const handleContentPosted = () => {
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

const formatTime = (time: string) => {
  const date = new Date(time)
  const now = new Date()
  const diff = now.getTime() - date.getTime()
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  return date.toLocaleDateString('zh-CN')
}

const handleCreateClick = () => {
  if (rightPanelRef.value) {
    rightPanelRef.value.expandCompose()
  }
}

const handleContentWheel = () => {
  // 内容流滚动时，侧边栏和分页跳动反馈
  triggerPanelBounce()
  triggerPaginationBounce()
}

const handlePanelWheel = (event: WheelEvent) => {
  // 阻止侧边栏区域的默认滚动行为
  event.preventDefault()
  event.stopPropagation()
  // 只触发跳动反馈
  triggerPanelBounce()
  triggerPaginationBounce()
}

const triggerPanelBounce = () => {
  panelBounce.value = false
  window.requestAnimationFrame(() => {
    panelBounce.value = true
    if (bounceTimer !== undefined) {
      window.clearTimeout(bounceTimer)
    }
    bounceTimer = window.setTimeout(() => {
      panelBounce.value = false
    }, 350)
  })
}

const triggerPaginationBounce = () => {
  paginationBounce.value = false
  window.requestAnimationFrame(() => {
    paginationBounce.value = true
    if (paginationBounceTimer !== undefined) {
      window.clearTimeout(paginationBounceTimer)
    }
    paginationBounceTimer = window.setTimeout(() => {
      paginationBounce.value = false
    }, 350)
  })
}

const toggleLike = async (contentId: number) => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }

  const isLiked = likeStatus.value[contentId]
  const content = contentList.value.find(c => c.id === contentId)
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

const handleRefresh = async () => {
  if (isRefreshing.value) return
  
  isRefreshing.value = true
  try {
    await loadContent()
    pageCache.clearHasNew()
    ElMessage.success('内容已刷新')
  } finally {
    isRefreshing.value = false
  }
}

const handleScroll = (e: Event) => {
  const target = e.target as HTMLElement
  // 下拉刷新：滚动到顶部时触发
  if (target.scrollTop === 0 && pageCache.hasNewContent()) {
    handleRefresh()
  }
}

onMounted(async () => {
  // 每次进入首页都重新加载内容，避免搜索后切换页面再返回时仍然使用旧数据
  await loadContent()
  
  if (userStore.isLoggedIn && !userStore.user) {
    userStore.fetchUserInfo()
  }
  
  // 监听双击首页刷新事件
  window.addEventListener('refresh-home-content', handleRefresh)
})

onBeforeUnmount(() => {
  if (bounceTimer !== undefined) clearTimeout(bounceTimer)
  if (paginationBounceTimer !== undefined) clearTimeout(paginationBounceTimer)
  
  // 保存当前数据到缓存
  pageCache.setCache({
    contentList: contentList.value,
    total: total.value,
    currentPage: currentPage.value
  })
  
  // 移除刷新事件监听
  window.removeEventListener('refresh-home-content', handleRefresh)
})
</script>

<style scoped lang="scss">
.home {
  min-height: 100vh;
  background-color: #FFFFFF;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-attachment: fixed;
  position: relative;
  padding-top: 0;
}

.main-content {
  padding: 0;
  margin: 0;
}

.page-container {
  padding: 0;
  margin: 0;
  width: 100%;
  box-sizing: border-box;
}

.page-layout {
  display: grid;
  grid-template-columns: 1fr minmax(500px, 800px) 360px 1fr;
  gap: 32px;
  width: 100%;
  margin: 0;
  padding: 20px 0;
  min-height: 100%;
  box-sizing: border-box;
}

/* 内容流：Grid 第2列 */
.content-column {
  grid-column: 2;
  overflow-y: auto;
  max-height: 100vh;
  /* 隐藏滚动条但保持滚动功能 */
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.content-column::-webkit-scrollbar {
  display: none;
}

/* 右侧栏：搜索/发布/消息 */
.right-panel-wrapper {
  grid-column: 3;
  display: block;
}

.left-panel, .right-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
  position: sticky;
  top: 20px;
  align-self: flex-start;
  max-height: calc(100vh - 40px);
  overflow-y: auto;
  /* 隐藏滚动条 */
  scrollbar-width: none;
  -ms-overflow-style: none;
  
  &::-webkit-scrollbar {
    display: none;
  }
}

.content-list .content-card {
  margin-bottom: 20px;
}

.content-text {
  // ES 高亮 mark 标签样式（蓝白系）
  :deep(mark) {
    background: rgba(96, 165, 250, 0.18);
    color: #1d4ed8;
    font-weight: 600;
    padding: 1px 3px;
    border-radius: 3px;
  }
}

/* 分页组件样式 - 固定在页面底部，磨砂玻璃质感 */
.pagination {
  position: fixed !important;
  bottom: 20px !important;
  left: 50% !important;
  transform: translateX(-50%) !important;
  z-index: 100 !important;
  background: rgba(255, 255, 255, 0.85) !important;
  backdrop-filter: blur(12px) !important;
  -webkit-backdrop-filter: blur(12px) !important;
  border-radius: 16px !important;
  padding: 12px 24px !important;
  margin: 0 !important;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.12) !important;
  border: 1px solid rgba(255, 255, 255, 0.3) !important;
  transition: transform 0.3s ease !important;
  width: auto !important;
  max-width: 90% !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  font-family: inherit !important;
  font-size: 14px !important;
  line-height: 1.5 !important;
  color: #606266 !important;
  box-sizing: border-box !important;
  pointer-events: auto !important;
}

/* 确保分页组件内部元素不受影响 */
.pagination :deep(.el-pagination__total),
.pagination :deep(.el-pagination__sizes),
.pagination :deep(.el-pagination__jump),
.pagination :deep(.btn-prev),
.pagination :deep(.btn-next),
.pagination :deep(.el-pager li) {
  font-family: inherit !important;
  font-size: 14px !important;
  color: #606266 !important;
  background: transparent !important;
  border: none !important;
  box-shadow: none !important;
}

.pagination :deep(.el-pager li.is-active) {
  background-color: #D32F2F !important;
  color: #fff !important;
}

.pagination :deep(.el-pager li:hover),
.pagination :deep(.btn-prev:hover),
.pagination :deep(.btn-next:hover) {
  color: #D32F2F !important;
}

.pagination-bounce {
  animation: pagination-bounce 0.4s ease !important;
}

.content-card {
  border: 1px solid var(--tw-border);
  border-radius: 16px;
  padding: 16px;
  transition: background 0.25s;

  &:hover {
    background: var(--tw-hover-bg);
  }
}

.content-header {
  display: flex; gap: 12px; margin-bottom: 10px;
  .nickname { font-weight: 600; }
  .time { font-size: 12px; color: var(--tw-text-secondary); }
}

.content-text {
  white-space: pre-wrap;
  margin: 10px 0 14px;
  font-size: 15px;
}

.content-footer {
  display: flex; gap: 24px; font-size: 13px; color: var(--tw-text-secondary);
  .stat-item { display:flex; align-items:center; gap:4px; cursor:pointer; }
  .stat-item.active { color: var(--tw-primary); }
}

@keyframes pagination-bounce {
  0%, 100% { 
    transform: translateX(-50%) translateY(0) !important; 
  }
  40% { 
    transform: translateX(-50%) translateY(-4px) !important; 
  }
  70% { 
    transform: translateX(-50%) translateY(1px) !important; 
  }
}

/* 侧边栏跳动动画 */
.panel-bounce {
  animation: sidebar-bounce 0.4s ease;
}

@keyframes sidebar-bounce {
  0%, 100% { transform: translateY(0); }
  40% { transform: translateY(-4px); }
  70% { transform: translateY(1px); }
}
</style>
