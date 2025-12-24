<template>
  <span v-if="!isSelf" class="follow-badge">
    <el-button
      :class="{ 'is-following': isFollowing }"
      :type="isFollowing ? 'default' : 'default'"
      size="small"
      :loading="loading"
      @click.stop="toggleFollow"
    >
      {{ isFollowing ? 'Following' : '关注' }}
    </el-button>
  </span>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { followUser, unfollowUser } from '@/api/user'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import type { User } from '@/types/user'

const props = defineProps<{
  userId: number
  profile?: User | null
}>()

const userStore = useUserStore()
const loading = ref(false)
const isFollowing = ref(false)

const isSelf = computed(() => userStore.user?.id === props.userId)

const loadFollowState = async () => {
  if (!userStore.isLoggedIn || isSelf.value) return

  // 如果父组件提供了 profile，则以它为主，且监听其 isFollowing 变化
  if (props.profile) {
    watch(
      () => props.profile && props.profile.isFollowing,
      (val) => {
        if (typeof val === 'boolean') {
          isFollowing.value = !!val
        }
      },
      { immediate: true }
    )
  } else {
    // 否则使用全局批量缓存，并在必要时触发批量加载
    const cachedUser = globalUserBatchLoader.getUser(props.userId)
    if (!cachedUser) {
      globalUserBatchLoader.addUsers([props.userId])
    }
    watch(
      () => globalUserBatchLoader.userProfileCache[props.userId],
      (newUser) => {
        if (newUser && typeof newUser.isFollowing === 'boolean') {
          isFollowing.value = !!newUser.isFollowing
        }
      },
      { immediate: true }
    )
  }
}

const toggleFollow = async () => {
  if (!userStore.isLoggedIn) {
    ElMessage.warning('请先登录')
    return
  }
  loading.value = true
  try {
    if (isFollowing.value) {
      await unfollowUser(props.userId)
      isFollowing.value = false
      globalUserBatchLoader.updateFollowStatus(props.userId, false)
      ElMessage.success('已取消关注')
    } else {
      await followUser(props.userId)
      isFollowing.value = true
      globalUserBatchLoader.updateFollowStatus(props.userId, true)
      ElMessage.success('关注成功')
    }
  } catch (e: any) {
    ElMessage.error(e?.response?.data?.message || '操作失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadFollowState()
})
</script>

<style scoped lang="scss">
.follow-badge {
  margin-left: 6px;
  
  :deep(.el-button) {
    padding: 4px 14px;
    font-size: 13px;
    height: 30px;
    line-height: 1;
    border-radius: 999px;
    font-weight: 500;
    transition: all 0.2s;

    // 未关注状态：简单浅蓝 + 白字，无毛玻璃/光晕
    &:not(.is-following) {
      background: #3b82f6;
      border: 1px solid #3b82f6;
      color: #ffffff;
      box-shadow: none;
      
      &:hover {
        background: #2563eb;
        border-color: #2563eb;
      }
    }
    
    // 已关注状态：更小的浅灰描边按钮（字体和按钮都变小）
    &.is-following {
      background: transparent;
      border: 1px solid var(--tw-border);
      color: var(--tw-text-secondary);
      font-size: 11px;
      padding: 2px 10px;
      height: 24px;
      cursor: pointer;
      
      &:hover {
        background: rgba(15, 23, 42, 0.55);
        border-color: rgba(148, 163, 184, 0.9);
        color: var(--tw-text);
      }
    }
  }
}
</style>


