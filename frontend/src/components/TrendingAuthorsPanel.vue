<template>
  <div class="trending-authors-panel side-card">
    <div class="panel-header">
      <h3>热门作者榜</h3>
      <p>最近活跃与互动较高的作者</p>
    </div>
    <template v-if="authors.length">
      <ul class="author-list">
        <li v-for="(a, i) in authors" :key="(a.userId || a.nickname) + i" class="author-item">
          <el-avatar 
            :src="getAuthorAvatar(a)" 
            :size="40" 
            class="author-avatar"
            @click.stop="goToUserProfile(a.userId)"
          />
          <div class="author-info" @click.stop="goToUserProfile(a.userId)">
            <div class="nickname-row">
              <span class="nickname">
                {{ getAuthorNickname(a) }}
              </span>
              <FollowBadge
                v-if="a.userId && userStore.user?.id !== a.userId"
                :user-id="a.userId"
                :profile="a.userId ? globalUserBatchLoader.getUser(a.userId) : null"
              />
            </div>
            <div class="meta">近贴 {{ a.count }} · 获赞 {{ a.likes }}</div>
          </div>
          <span class="rank">#{{ i + 1 }}</span>
        </li>
      </ul>
    </template>
    <el-empty v-else description="暂无数据" />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import FollowBadge from '@/components/common/FollowBadge.vue'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'

interface AuthorInfo {
  userId?: number
  avatar?: string
  nickname?: string
  count: number
  likes: number
}

const props = defineProps<{
  authors: AuthorInfo[]
}>()

const router = useRouter()
const userStore = useUserStore()

const getAuthorAvatar = (author: AuthorInfo) => {
  if (author.userId) {
    const profile = globalUserBatchLoader.getUser(author.userId)
    return profile?.avatar || author.avatar || 'https://via.placeholder.com/40'
  }
  return author.avatar || 'https://via.placeholder.com/40'
}

const getAuthorNickname = (author: AuthorInfo) => {
  if (author.userId) {
    const profile = globalUserBatchLoader.getUser(author.userId)
    if (profile?.nickname) return profile.nickname
  }
  return author.nickname || '匿名'
}

const goToUserProfile = (userId?: number) => {
  if (userId) {
    router.push(`/user/${userId}`)
  }
}
</script>

<style scoped lang="scss">
.side-card {
  width: 100%;
  box-sizing: border-box;
  background: var(--tw-bg-elevated);
  border: 1px solid var(--tw-border);
  padding: 20px;
  border-radius: 16px;
  margin-bottom: 20px;
  // 添加浅蓝色渐变效果
  background: linear-gradient(135deg, rgba(37, 99, 235, 0.05) 0%, rgba(59, 130, 246, 0.08) 100%);
  border: 1px solid rgba(37, 99, 235, 0.15);
}

.trending-authors-panel {
  position: sticky;
  top: 20px;
  
  .panel-header {
    margin-bottom: 14px; // 减少一点间距，为作者流留出空间
    
    h3 {
      margin: 0 0 8px 0;
      font-size: 18px;
      font-weight: 700;
      color: var(--tw-text);
    }
    
    p {
      margin: 0;
      font-size: 13px;
      color: var(--tw-text-secondary);
    }
  }
  
  .author-list {
    list-style: none;
    margin: 0;
    padding: 0;
    display: flex;
    flex-direction: column;
    gap: 12px;
    // 作者流与红色框区域留出空间（1-2px）
    margin-top: 2px;
  }
  
  .author-item {
    display: flex;
    align-items: center;
    gap: 10px;
    padding: 8px;
    border-radius: 8px;
    transition: background 0.2s;
    
    &:hover {
      background: var(--tw-hover-bg);
    }
  }
  
  .author-avatar {
    cursor: pointer;
    flex-shrink: 0;
  }
  
  .author-info {
    flex: 1;
    cursor: pointer;
    min-width: 0;
    
    .nickname-row {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 4px;
    }
    
    .nickname {
      font-weight: 500;
      color: var(--tw-text);
      font-size: 14px;
    }
    
    .meta {
      font-size: 12px;
      color: var(--tw-text-secondary);
    }
  }
  
  .rank {
    font-size: 12px;
    color: var(--tw-primary);
    font-weight: 600;
    flex-shrink: 0;
  }
}
</style>

