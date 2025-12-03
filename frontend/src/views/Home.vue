<template>
  <div class="home" :style="{ backgroundImage: `url(${selectedBackground})` }">
    <Header @create="handleCreateClick" />
    <el-container>
      <el-main class="main-content">
        <div class="page-container">
          <div class="page-layout">
            <div class="left-panel-wrapper" @wheel="handlePanelWheel">
              <div :class="['left-panel', { 'panel-bounce': panelBounce }]">
                <LeftPanel
                  :hot-contents="hotContents"
                  :active-authors="activeAuthors"
                />
              </div>
            </div>

            <div class="content-column" @wheel="handleContentWheel">
              <div class="content-list">
                <el-card
                  v-for="content in contentList"
                  :key="content.id"
                  class="content-card"
                  shadow="hover"
                >
                  <div class="content-header">
                    <el-avatar :src="content.avatar" :size="40" />
                    <span class="nickname">
                      {{ globalUserBatchLoader.getUser(content.userId!)?.nickname || content.nickname }}
                    </span>
                    <FollowBadge
                      v-if="content.userId && userStore.user?.id !== content.userId"
                      :user-id="content.userId"
                      :profile="globalUserBatchLoader.getUser(content.userId!)"
                    />
                    <span class="time">{{ formatTime(content.createTime) }}</span>
                  </div>
                  <div class="content-text" @click="viewDetail(content.id)">
                    <span v-if="content.highlightedText" v-html="content.highlightedText"></span>
                    <span v-else>{{ content.text }}</span>
                  </div>
                  <div class="content-footer">
                    <span class="stat-item">
                      <el-icon><View /></el-icon>
                      {{ content.viewCount }}
                    </span>
                    <span
                      v-if="userStore.isLoggedIn"
                      class="stat-item like-item"
                      :class="{ 'is-liked': likeStatus[content.id] }"
                      @click.stop="toggleLike(content.id)"
                    >
                      <el-icon>
                        <svg v-if="likeStatus[content.id]" viewBox="0 0 24 24" width="1em" height="1em" fill="currentColor" xmlns="http://www.w3.org/2000/svg">
                          <path d="M7.5 21H2a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1h2.5l1.5-4.5c.3-1 1.2-1.7 2.2-1.7h.6c.3 0 .6.1.8.3l4.4 3.7c.3.3.5.7.5 1.1v8.1c0 .8-.6 1.4-1.4 1.4h-4.7zm13-6h-3.5c-.3 0-.5.2-.5.5v5c0 .3.2.5.5.5h3.5c.8 0 1.5-.7 1.5-1.5v-3c0-.8-.7-1.5-1.5-1.5z"/>
                        </svg>
                        <svg v-else viewBox="0 0 24 24" width="1em" height="1em" fill="none" stroke="currentColor" stroke-width="1.5" xmlns="http://www.w3.org/2000/svg">
                          <path d="M7.5 21H2a1 1 0 0 1-1-1v-8a1 1 0 0 1 1-1h2.5l1.5-4.5c.3-1 1.2-1.7 2.2-1.7h.6c.3 0 .6.1.8.3l4.4 3.7c.3.3.5.7.5 1.1v8.1c0 .8-.6 1.4-1.4 1.4h-4.7zm13-6h-3.5c-.3 0-.5.2-.5.5v5c0 .3.2.5.5.5h3.5c.8 0 1.5-.7 1.5-1.5v-3c0-.8-.7-1.5-1.5-1.5z"/>
                        </svg>
                      </el-icon>
                      {{ content.likeCount ?? 0 }}
                    </span>
                    <span
                      v-if="userStore.isLoggedIn"
                      class="stat-item favorite-item"
                      :class="{ 'is-favorited': favoriteStatus[content.id] }"
                      @click.stop="toggleFavorite(content.id)"
                    >
                      <el-icon>
                        <StarFilled v-if="favoriteStatus[content.id]" />
                        <Star v-else />
                      </el-icon>
                      {{ favoriteCounts[content.id] ?? 0 }}
                    </span>
                  </div>
                </el-card>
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
import { View, Star, StarFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { getContentList } from '@/api/content'
import { addFavorite, removeFavorite } from '@/api/favorite'
import { addLike, removeLike } from '@/api/like'
import { batchGetContentStatus } from '@/api/contentStatus'
import type { Content } from '@/types/content'
import Header from '@/components/Header.vue'
import LeftPanel from '@/components/home/LeftPanel.vue'
import RightPanel from '@/components/home/RightPanel.vue'
import FollowBadge from '@/components/common/FollowBadge.vue'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'

type ApiSuccess<T> = {
  code: number
  data: T
  message?: string
}

const router = useRouter()
const userStore = useUserStore()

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

const backgroundImages = [
  'https://d00.paixin.com/thumbs/1683844/23082334/staff_1024.jpg',
  'https://bpic.588ku.com/video_listen/588ku_pic/24/05/10/8e9c7670704dee84e3f4b80dd487b6f7_snapshot_t0.jpg'
]
const selectedBackground = ref(backgroundImages[Math.floor(Math.random() * backgroundImages.length)])

const favoriteStatus = ref<Record<number, boolean>>({})
const favoriteCounts = ref<Record<number, number>>({})
const likeStatus = ref<Record<number, boolean>>({})

const hotContents = ref<Content[]>([])
const activeAuthors = ref<Array<{ userId?: number; avatar?: string; nickname: string; count: number; likes: number }>>(
  []
)

let searchParams: Record<string, any> = {}

const loadContent = async () => {
  loading.value = true
  try {
    const response = await getContentList(currentPage.value, pageSize.value, searchParams)
    const payload = (response.data as unknown as ApiSuccess<any>).data
    const rawList = payload?.records ?? payload?.list ?? []
    contentList.value = rawList.map((content: any) => {
      if (content.text && content.text.includes('<mark>')) {
        content.highlightedText = content.text
          .replace(/<mark>/g, '<span class="highlight-keyword">')
          .replace(/<\/mark>/g, '</span>')
      }
      return content
    })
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

const loadHotContentsAndAuthors = async () => {
  try {
    const response = await getContentList(1, 50)
    const payload = (response.data as unknown as ApiSuccess<any>).data
    const rawList = payload?.records ?? payload?.list ?? []
    if (rawList.length > 0) {
      hotContents.value = [...rawList]
        .sort((a: Content, b: Content) => (b.likeCount ?? 0) - (a.likeCount ?? 0))
        .slice(0, 4)

      // 按 userId 聚合活跃作者，便于后续批量查询用户档案
      const map = new Map<
        number,
        {
          userId?: number
          avatar?: string
          nickname: string
          count: number
          likes: number
        }
      >()
      for (const c of rawList as any[]) {
        const uid = c.userId as number | undefined
        if (!uid) continue
        const name = c.nickname || '匿名'
        const existing = map.get(uid) || {
          userId: uid,
          avatar: c.avatar as string | undefined,
          nickname: name,
          count: 0,
          likes: 0
        }
        existing.count += 1
        existing.likes += c.likeCount ?? 0
        existing.avatar ||= c.avatar
        existing.nickname = name
        map.set(uid, existing)
      }
      activeAuthors.value = Array.from(map.values())
        .sort((a, b) => b.likes - a.likes || b.count - a.count)
        .slice(0, 5)
    }
  } catch (error) {
    console.error('加载热点内容和活跃作者失败:', error)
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

// 批量加载首页涉及到的用户档案信息（昵称、头像、是否已关注）
const loadUserProfilesForHome = () => {
  const ids: number[] = []
  ;(contentList.value as any[]).forEach((c) => {
    if (c.userId) ids.push(c.userId)
  })
  ;(hotContents.value as any[]).forEach((c) => {
    if (c.userId) ids.push(c.userId)
  })
  activeAuthors.value.forEach((a) => {
    if (a.userId) ids.push(a.userId)
  })

  if (ids.length > 0) {
    // 使用全局批量查询管理器，自动合并请求
    globalUserBatchLoader.addUsers(ids)
  }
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

onMounted(async () => {
  await loadContent()
  await loadHotContentsAndAuthors()
  await loadUserProfilesForHome()
  if (userStore.isLoggedIn && !userStore.user) {
    userStore.fetchUserInfo()
  }
})

onBeforeUnmount(() => {
  if (bounceTimer !== undefined) clearTimeout(bounceTimer)
  if (paginationBounceTimer !== undefined) clearTimeout(paginationBounceTimer)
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
}

.main-content {
  padding: 0;
  margin: 0;
  width: 100%;
  display: flex;
  justify-content: center;
}

.page-container {
  padding: 0;
  margin: 0;
  margin-top: 5px; /* 距离header下沿5px */
  width: 100%;
  display: flex;
  justify-content: center;
}

.page-layout {
  display: flex;
  gap: 32px;
  justify-content: center;
  align-items: flex-start;
  padding: 0;
  margin: 0;
  width: 100%;
  max-width: 100%;
}

.content-column {
  width: 864px; /* 360px * 2.4 = 864px */
  flex-shrink: 0;
  position: relative;
  overflow-y: auto;
  max-height: calc(100vh - 69px); /* 64px header + 5px 间距 */
  /* 隐藏滚动条但保持滚动功能 */
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* IE 和 Edge */
  
  &::-webkit-scrollbar {
    display: none; /* Chrome, Safari, Opera */
  }
}

.left-panel-wrapper, .right-panel-wrapper {
  width: 360px;
  flex-shrink: 0;
  overflow: hidden; /* 禁止侧边栏滚动 */
}

.left-panel, .right-panel {
  width: 360px;
  display: flex;
  flex-direction: column;
  gap: 16px;
  position: sticky;
  top: 69px; /* 64px header + 5px 间距 */
  align-self: flex-start;
  transition: transform 0.3s ease;
  /* 允许内容溢出，但不允许容器本身滚动 */
  overflow: visible;
}

.content-list .content-card {
  margin-bottom: 20px;
}

.content-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  
  .nickname {
    font-weight: 500;
    color: #212121;
    font-size: 15px;
    flex-shrink: 0;
  }
  
  .time {
    margin-left: auto;
    font-size: 12px;
    color: #9E9E9E;
    flex-shrink: 0;
  }
}

.content-text {
  :deep(.highlight-keyword) {
    background: linear-gradient(135deg, rgba(255, 152, 0, 0.3) 0%, rgba(255, 193, 7, 0.25) 100%);
    color: #FF6F00;
    font-weight: 600;
    padding: 2px 4px;
    border-radius: 3px;
    box-shadow: 0 1px 2px rgba(255, 152, 0, 0.2);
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
