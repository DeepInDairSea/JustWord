<template>
  <nav class="left-nav">
    <div class="logo" @click="$router.push('/')">
      <svg class="logo-mark" viewBox="0 0 248 204" width="38" aria-hidden="true">
        <path
          fill="currentColor"
          d="M222.29 24.01c-19.86 8.8-34.94 12.49-51.18 14.83 10.2-6.11 25.19-20.73 29.45-34.84-18.47 10.93-38.96 19.08-62.1 23.45A44.06 44.06 0 0 0 122.4 0c-24.4 0-44.2 19.96-44.2 44.6 0 3.49.35 6.9 1.08 10.17C52.08 52.11 27.64 38.73 11.27 17.06 7.96 22.33 6 28.27 6 34.68c0 15.32 7.47 28.79 18.84 36.72-7.04-.24-17.23-2.45-23.86-6.23v.63c0 21.39 14.7 39.25 34.2 43.33-3.58.99-7.41 1.55-11.28 1.55-2.77 0-5.46-.27-8.09-.8 5.48 17.53 21.4 30.3 40.25 30.67C31.66 154.52 14.9 162.2 0 162.2c-2.56 0-5.08-.14-7.55-.44C11.47 174.41 25.13 180 39.9 180c47.86 0 74.02-41.72 74.02-77.88 0-1.18-.03-2.35-.07-3.51 12.82-9.49 23.96-21.32 32.76-34.8Z"/>
      </svg>
    </div>

    <ul class="menu">
      <li :class="{ active: isRoute('/') }" @click="nav('/')" @dblclick="handleHomeDoubleClick">
        <el-icon><House /></el-icon>
        <span>首页</span>
      </li>
      <li :class="{ active: isRoute('/explore') }" @click="nav('/explore')">
        <el-icon><Search /></el-icon>
        <span>发现</span>
      </li>
      <li :class="{ active: isRoute('/messages') }" @click="nav('/messages')">
        <el-icon><ChatDotRound /></el-icon>
        <span>消息</span>
      </li>
      <li :class="{ active: isRoute('/profile') }" @click="nav('/profile')">
        <el-icon><User /></el-icon>
        <span>我的</span>
      </li>
      <li :class="{ active: isRoute('/settings') }" @click="nav('/settings')">
        <el-icon><Setting /></el-icon>
        <span>设置</span>
      </li>
    </ul>

    <!-- 用户头像和下拉菜单 -->
    <div v-if="userStore.isLoggedIn" class="user-section">
      <el-dropdown trigger="click" @command="handleCmd" placement="top-start">
        <div class="user-trigger">
          <el-avatar :src="userStore.user?.avatar" :size="40" />
          <div class="info">
            <div class="nickname">{{ userStore.user?.nickname || '未命名' }}</div>
            <div class="uid">@{{ userStore.user?.username }}</div>
          </div>
          <el-icon class="more-icon"><MoreFilled /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="profile">个人资料</el-dropdown-item>
            <el-dropdown-item command="settings">设置</el-dropdown-item>
            <el-dropdown-item command="switch" divided>切换账号</el-dropdown-item>
            <el-dropdown-item command="logout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <!-- 未登录按钮 -->
    <div v-else class="guest-buttons">
      <el-button type="primary" @click="router.push('/login')">登录</el-button>
      <el-button plain @click="router.push('/register')">注册</el-button>
    </div>
  </nav>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { House, Search, ChatDotRound, User, Setting, MoreFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isRoute = (path: string) => route.path === path
const nav = (path: string) => {
  if (route.path !== path) router.push(path)
}

const handleCmd = (cmd: string) => {
  if (cmd === 'profile') router.push('/profile')
  else if (cmd === 'settings') router.push('/settings')
  else if (cmd === 'switch') router.push('/login')
  else if (cmd === 'logout') userStore.logoutAction().then(() => router.push('/login'))
}

const handleHomeDoubleClick = () => {
  if (route.path === '/') {
    // 触发首页刷新事件
    window.dispatchEvent(new CustomEvent('refresh-home-content'))
  }
}
</script>

<style scoped lang="scss">
.left-nav {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  width: 240px;
  background: var(--tw-bg);
  border-right: 1px solid var(--tw-border);
  color: var(--tw-text);
  display: flex;
  flex-direction: column;
  padding: 20px 12px;
  transition: background 0.3s, border-color 0.3s;
}
.logo {
  margin-bottom: 24px;
  cursor: pointer;
  color: #1d9bf0;
}
.menu {
  list-style: none;
  padding: 0;
  margin: 0;
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.menu li {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 18px;
  padding: 10px 14px;
  border-radius: 24px;
  cursor: pointer;
  transition: background 0.25s;
}
.menu li:hover {
  background: rgba(255, 255, 255, 0.08);
  color: var(--tw-primary);
}
.menu li:hover .el-icon {
  color: var(--tw-primary);
}
.menu li.active {
  font-weight: 600;
  background: rgba(29, 155, 240, 0.25);
  color: var(--tw-primary);
}
.menu li.active .el-icon {
  color: var(--tw-primary);
}
.menu li span {
  white-space: nowrap;
}
.user-section {
  margin-top: auto;
  padding-top: 12px;
}

.user-trigger {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  border-radius: 24px;
  cursor: pointer;
  transition: background 0.2s;
  
  &:hover {
    background: var(--tw-hover-bg);
  }
  
  .info {
    flex: 1;
    overflow: hidden;
    
    .nickname {
      font-weight: 600;
      font-size: 14px;
      color: var(--tw-text);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
    
    .uid {
      font-size: 12px;
      color: var(--tw-text-secondary);
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  }
  
  .more-icon {
    color: var(--tw-text);
    font-size: 18px;
  }
}

.guest-buttons {
  margin-top: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 0 12px;
  
  .el-button {
    width: 100%;
  }
}

@media (max-width: 1024px) {
  .left-nav {
    width: 72px;
    padding: 20px 8px;
  }
  /* 只显示图标，隐藏文字 */
  .menu li span {
    display: none;
  }
  .menu li {
    justify-content: center;
  }
  .main-wrapper {
    margin-left: 72px;
  }
}
</style>
