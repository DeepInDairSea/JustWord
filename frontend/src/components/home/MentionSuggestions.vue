<template>
  <transition name="fade">
    <div v-if="visible" class="mention-suggestions card-dark">
      <div v-if="loading" class="placeholder">正在搜索用户...</div>
      <div v-else-if="suggestions.length === 0" class="placeholder">没有匹配的用户</div>
      <ul v-else class="suggestion-list">
        <li
          v-for="user in suggestions"
          :key="user.id"
          class="suggestion-item"
          @click="$emit('select', user)"
        >
          <el-avatar :size="32" :src="user.avatar" />
          <div class="user-info">
            <div class="nickname">
              <span class="mention-highlight">@{{ user.nickname }}</span>
            </div>
            <div class="username">{{ user.username }}</div>
          </div>
        </li>
      </ul>
    </div>
  </transition>
</template>

<script setup lang="ts">
import type { User } from '@/types/user'

defineProps<{
  visible: boolean
  suggestions: User[]
  loading?: boolean
}>()

defineEmits<{
  select: [User]
}>()
</script>

<style scoped lang="scss">
.mention-suggestions {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 100%;
  margin-bottom: 8px;
  padding: 10px 12px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(6px);
  border-radius: 14px;
  box-shadow: 0 12px 36px rgba(0, 0, 0, 0.12);
  max-height: 240px;
  overflow: hidden;
  z-index: 10;
}

.suggestion-list {
  list-style: none;
  margin: 0;
  padding: 6px;
  display: flex;
  gap: 12px;
  overflow-x: auto;
  overflow-y: hidden;
  align-items: center;
}

.suggestion-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  cursor: pointer;
  transition: transform 0.15s ease, background 0.15s ease;
  min-width: 96px;
  border-radius: 12px;

  &:hover {
    background: rgba(198, 40, 40, 0.08);
    transform: translateY(-2px);
  }
}

.user-info {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.nickname {
  font-weight: 600;
  font-size: 12px;
  line-height: 1.2;
}

.username {
  font-size: 11px;
  color: #666;
  line-height: 1.2;
}

.placeholder {
  padding: 8px;
  color: #9e9e9e;
  font-size: 13px;
}

.mention-highlight {
  color: #1976d2;
  background: rgba(25, 118, 210, 0.12);
  padding: 0 4px;
  border-radius: 6px;
  font-weight: 600;
  box-shadow: 0 0 0 1px rgba(25, 118, 210, 0.35);
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: translateY(6px);
}
</style>

