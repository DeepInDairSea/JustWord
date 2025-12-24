<template>
  <el-card class="content-card card-dark">
    <div class="content-header">
      <el-avatar 
        :src="userProfile?.avatar" 
        :size="40" 
        class="user-avatar"
        @click.stop="goToUserProfile"
      />
      <div class="user-info">
        <div class="user-name-row" @click.stop="goToUserProfile">
          <div class="nickname">
            {{ userProfile?.nickname || '用户' + content.userId }}
          </div>
          <div class="username" v-if="userProfile?.username">
            @{{ userProfile.username }}
          </div>
          <!-- 关注按钮贴近用户名 -->
          <FollowBadge
            v-if="content.userId && !isSelf"
            :user-id="content.userId"
            :profile="userProfile"
          />
        </div>
        <div class="time">{{ formatTime(content.createTime) }}</div>
      </div>
    </div>

    <div class="content-text" @click="$emit('view-detail', content.id)">
      <span v-if="content.highlightedText" v-html="content.highlightedText"></span>
      <span v-else v-html="content.text"></span>
    </div>

    <div class="content-footer">
      <span class="stat-item">
        <el-icon><View /></el-icon>{{ content.viewCount }}
      </span>
      <span
        v-if="showInteraction"
        class="stat-item"
        :class="{ active: isLiked }"
        @click.stop="$emit('toggle-like', content.id)"
      >
        <el-icon><StarFilled /></el-icon>{{ content.likeCount }}
      </span>
      <span
        v-if="showInteraction"
        class="stat-item"
        :class="{ active: isFavorited }"
        @click.stop="$emit('toggle-favorite', content.id)"
      >
        <el-icon><Star /></el-icon>{{ favoriteCount }}
      </span>
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { View, Star, StarFilled } from '@element-plus/icons-vue'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { useUserStore } from '@/stores/user'
import FollowBadge from '@/components/common/FollowBadge.vue'
import type { Content } from '@/types/content'

const props = defineProps<{
  content: Content
  isLiked?: boolean
  isFavorited?: boolean
  favoriteCount?: number
  showInteraction?: boolean
}>()

const emit = defineEmits<{
  'view-detail': [id: number]
  'toggle-like': [id: number]
  'toggle-favorite': [id: number]
}>()

const router = useRouter()
const userStore = useUserStore()
const userProfile = computed(() => globalUserBatchLoader.getUser(props.content.userId))
const isSelf = computed(() => userStore.user?.id === props.content.userId)

const goToUserProfile = () => {
  if (props.content.userId) {
    router.push(`/user/${props.content.userId}`)
  }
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
</script>

<style scoped lang="scss">
.content-card {
  border: 1px solid var(--tw-border);
  border-radius: 16px;
  padding: 16px;
  margin-bottom: 12px;
  transition: background 0.25s;
  cursor: pointer;

  &:hover {
    background: var(--tw-hover-bg);
  }
}

.content-header {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
  align-items: flex-start;
  
  .user-avatar {
    cursor: pointer;
    flex-shrink: 0;
    transition: transform 0.2s;
    
    &:hover {
      transform: scale(1.05);
    }
  }
  
  .user-info {
    flex: 1;
    min-width: 0;
    
    .user-name-row {
      display: flex;
      align-items: center;
      gap: 8px;
      flex-wrap: wrap;
    }
    
    .nickname {
      font-weight: 600;
      color: var(--tw-text);
      
      &:hover {
        opacity: 0.9;
      }
    }
    
    .username {
      font-size: 12px;
      color: var(--tw-text-secondary);
      
      &:hover {
        opacity: 0.9;
      }
    }
    
    .time {
      font-size: 12px;
      color: var(--tw-text-secondary);
      margin-top: 2px;
    }
  }
}

.content-text {
  white-space: pre-wrap;
  margin: 10px 0 14px;
  font-size: 15px;
  color: var(--tw-text);

  // ES 高亮 mark 标签样式
  :deep(mark) {
    background: rgba(96, 165, 250, 0.2);
    color: #bfdbfe;
    padding: 1px 3px;
    border-radius: 3px;
  }
}

.content-footer {
  display: flex;
  gap: 24px;
  font-size: 13px;
  color: var(--tw-text-secondary);
  
  .stat-item {
    display: flex;
    align-items: center;
    gap: 4px;
    cursor: pointer;
    transition: color 0.2s;
    
    &:hover {
      color: var(--tw-primary);
    }
    
    &.active {
      color: var(--tw-primary);
    }
  }
}
</style>

