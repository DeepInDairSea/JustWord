<template>
  <el-header class="header">
    <div class="header-content">
      <div class="logo" @click="$router.push('/')">
        <svg class="logo-mark" width="28" height="28" viewBox="0 0 48 48" fill="none" xmlns="http://www.w3.org/2000/svg" aria-hidden="true">
          <defs>
            <linearGradient id="zgRed" x1="0" y1="0" x2="1" y2="1">
              <stop offset="0%" stop-color="#E53935"/>
              <stop offset="100%" stop-color="#D32F2F"/>
            </linearGradient>
          </defs>
          <path d="M8 10a6 6 0 0 1 6-6h20a6 6 0 0 1 6 6v14a6 6 0 0 1-6 6H24l-8 8v-8h-2a6 6 0 0 1-6-6V10z" fill="url(#zgRed)"/>
          <rect x="19" y="12" width="3" height="14" rx="1.5" fill="#fff" opacity="0.95"/>
          <rect x="26" y="12" width="9" height="3" rx="1.5" fill="#fff" opacity="0.95"/>
          <rect x="22" y="20" width="13" height="3" rx="1.5" fill="#fff" opacity="0.95"/>
        </svg>
        <span class="logo-text">只言</span>
      </div>
      <div class="header-actions">
        <template v-if="userStore.isLoggedIn">
          <el-button type="primary" @click="handleCreateClick">
            <el-icon><Plus /></el-icon>
            创作
          </el-button>
          <el-button link @click="handleSwitchAccount">切换账号</el-button>
          <el-button link type="danger" @click="handleLogout">退出登录</el-button>
          <el-dropdown @command="handleCommand" trigger="click">
            <span class="user-info">
              <el-avatar :src="userStore.user?.avatar" :size="32" />
              <span class="username">{{ userStore.user?.nickname || '未命名用户' }}</span>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="usercenter">个人主页</el-dropdown-item>
                <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                <el-dropdown-item command="likes">我的点赞</el-dropdown-item>
                <el-dropdown-item command="statistics">数据统计</el-dropdown-item>
                <el-dropdown-item command="profile">个人信息</el-dropdown-item>
                <el-dropdown-item command="switch">切换账号</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <template v-else>
          <el-button @click="$router.push('/login')">登录</el-button>
          <el-button type="primary" @click="$router.push('/register')">注册</el-button>
        </template>
      </div>
    </div>
  </el-header>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const emit = defineEmits<{
  create: []
}>()

const router = useRouter()
const userStore = useUserStore()

const handleCreateClick = () => {
  emit('create')
}

const handleLogout = () => {
  userStore.logoutAction()
  router.push('/login')
  ElMessage.success('已退出登录，请重新登录')
}

const handleSwitchAccount = () => {
  userStore.logoutAction()
  router.push('/login')
  ElMessage.info('请使用其他账号登录')
}

const handleCommand = (command: string) => {
  if (command === 'favorites') {
    if (!userStore.isLoggedIn || !userStore.user?.id) {
      ElMessage.warning('请先登录')
      router.push('/login')
      return
    }
    router.push(`/user/${userStore.user.id}?mode=favorites`)
    return
  }
  if (command === 'likes') {
    if (!userStore.isLoggedIn || !userStore.user?.id) {
      ElMessage.warning('请先登录')
      router.push('/login')
      return
    }
    router.push(`/user/${userStore.user.id}?mode=likes`)
    return
  }
  if (command === 'usercenter') {
    if (!userStore.isLoggedIn || !userStore.user?.id) {
      ElMessage.warning('请先登录')
      router.push('/login')
      return
    }
    router.push(`/user/${userStore.user.id}`)
  } else if (command === 'statistics') {
    if (!userStore.isLoggedIn || !userStore.user?.id) {
      ElMessage.warning('请先登录')
      router.push('/login')
      return
    }
    router.push(`/user/${userStore.user.id}?mode=statistics`)
  } else if (command === 'profile') {
    if (!userStore.isLoggedIn) {
      ElMessage.warning('请先登录')
      router.push('/login')
      return
    }
    router.push('/profile')
  } else if (command === 'switch') {
    handleSwitchAccount()
  } else if (command === 'logout') {
    handleLogout()
  }
}
</script>

<style scoped lang="scss">
.header {
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.9) 0%, rgba(255, 245, 245, 0.85) 100%);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(224, 224, 224, 0.3);
  padding: 0;
  height: 64px;
  line-height: 64px;
  position: sticky;
  top: 0;
  z-index: 30;
  box-shadow: 0 4px 20px rgba(0, 0, 0, 0.08);
  width: 100%;
  margin: 0;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
  width: 100%;
  padding: 0;
  margin: 0;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  user-select: none;
  padding-left: 24px;
  
  .logo-mark {
    flex-shrink: 0;
  }
  
  .logo-text {
    font-size: 20px;
    font-weight: 600;
    color: #D32F2F;
  }
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  user-select: none;
  
  .logo-mark {
    flex-shrink: 0;
  }
  
  .logo-text {
    font-size: 20px;
    font-weight: 600;
    color: #D32F2F;
  }
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-right: 24px;
  
  .user-info {
    display: flex;
    align-items: center;
    gap: 8px;
    cursor: pointer;
    padding: 4px 8px;
    border-radius: 8px;
    transition: background-color 0.2s;
    
    &:hover {
      background-color: rgba(0, 0, 0, 0.04);
    }
    
    .username {
      font-size: 14px;
      color: #212121;
      max-width: 120px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }
  }
}
</style>

