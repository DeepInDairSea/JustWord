<template>
  <div>
    <header class="top-bar">
      <h1>JustWord 后台管理</h1>
      <div class="right" v-if="isLoggedIn">
        <span class="status">{{ headerStatus }}</span>
        <button class="ghost" @click="handleLogout">退出</button>
      </div>
    </header>

    <main class="container" v-if="!isLoggedIn">
      <AdminLogin @status="handleStatus" @logged-in="refreshLoginState" />
    </main>

    <div v-else class="layout">
      <aside class="sider">
        <div class="sider-title">管理功能</div>
        <div 
          class="sider-item" 
          :class="{ active: activeKey === 'cache' }" 
          @click="activeKey = 'cache'"
        >
          用户缓存
        </div>
      </aside>
      <main class="content">
        <div class="content-header">
          <h2 v-if="activeKey === 'cache'">用户缓存管理</h2>
          <span class="status">{{ headerStatus }}</span>
        </div>
        <CacheLoader @status="handleStatus" v-if="activeKey === 'cache'" />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import CacheLoader from './components/CacheLoader.vue'
import AdminLogin from './components/AdminLogin.vue'

const headerStatus = ref('待操作')
const token = ref<string | null>(null)
const activeKey = ref<'cache'>('cache')

const isLoggedIn = computed(() => !!token.value)

const refreshLoginState = () => {
  token.value = localStorage.getItem('accessToken')
  headerStatus.value = token.value ? '已登录' : '未登录'
}

const handleLogout = () => {
  localStorage.removeItem('accessToken')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('userInfo')
  refreshLoginState()
}

const handleStatus = (text: string) => {
  headerStatus.value = text
}

onMounted(() => {
  refreshLoginState()
})
</script>

<style scoped>
.top-bar {
  background: var(--card);
  border-bottom: 1px solid var(--border);
  padding: 14px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
  position: sticky;
  top: 0;
  z-index: 10;
}

.top-bar h1 {
  margin: 0;
  font-size: 18px;
  color: var(--primary);
}

.container {
  max-width: 1080px;
  margin: 30px auto;
  padding: 0 20px 30px;
}

.layout {
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 16px;
  max-width: 1200px;
  margin: 24px auto;
  padding: 0 20px 30px;
}

.sider {
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 16px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}

.sider-title {
  font-weight: 600;
  margin-bottom: 12px;
  color: var(--primary);
}

.sider-item {
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.2s;
}

.sider-item:hover {
  background: var(--hover, #f5f5f5);
}

.sider-item.active {
  background: rgba(198, 40, 40, 0.08);
  color: var(--primary);
  font-weight: 600;
}

.content {
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: 10px;
  padding: 18px;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.04);
}

.content-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.ghost {
  background: transparent;
  color: var(--primary);
  border: 1px solid var(--primary);
  padding: 8px 12px;
}

.notice {
  margin-top: 12px;
  color: var(--muted);
}
</style>

