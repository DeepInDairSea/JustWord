<template>
  <div class="card">
    <h2>缓存管理：加载 MySQL 用户数据到 Redis</h2>
    <p class="status">调用后端 /admin/cache/users/load 接口，将用户列表写入 Redis。</p>

    <div class="actions">
      <button :disabled="loading" @click="handleLoad">
        {{ loading ? '执行中...' : '执行加载' }}
      </button>
      <span class="status">{{ actionStatus }}</span>
    </div>

    <h3>返回数据</h3>
    <pre>{{ resultText }}</pre>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'

const loading = ref(false)
const actionStatus = ref('待操作')
const result = ref<any>(null)

const emit = defineEmits<{
  status: [string]
}>()

const resultText = computed(() => {
  if (result.value === null) return '尚未加载'
  try {
    return JSON.stringify(result.value, null, 2)
  } catch (e) {
    return String(result.value)
  }
})

const handleLoad = async () => {
  const token = localStorage.getItem('accessToken') || ''
  if (!token) {
    actionStatus.value = '请先登录'
    result.value = '未登录，无法调用'
    emit('status', '未登录')
    return
  }

  loading.value = true
  actionStatus.value = '请求 /admin/cache/users/load'
  emit('status', '执行中...')
  result.value = '加载中...'
  try {
    const res = await fetch('/api/admin/cache/users/load', {
      headers: { Authorization: `Bearer ${token}` },
      credentials: 'include'
    })
    const data = await res.json()
    result.value = data
    actionStatus.value = '完成'
    emit('status', '完成')
  } catch (error: any) {
    result.value = error?.message || '未知错误'
    actionStatus.value = '失败，请检查后端服务'
    emit('status', '失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.actions {
  display: flex;
  gap: 10px;
  align-items: center;
  margin-top: 10px;
}

h2 {
  margin: 0 0 12px;
  font-size: 16px;
}
</style>

