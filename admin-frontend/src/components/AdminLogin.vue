<template>
  <div class="card">
    <h2>管理员登录</h2>
    <p class="status">使用管理员账号登录以调用后台管理接口。</p>

    <div class="form">
      <label>
        用户名
        <input v-model="username" placeholder="admin" />
      </label>
      <label>
        密码
        <input v-model="password" type="password" placeholder="密码" />
      </label>
      <button :disabled="loading" @click="handleLogin">
        {{ loading ? '登录中...' : '登录' }}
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
const username = ref('')
const password = ref('')

const emit = defineEmits<{
  'logged-in': []
  status: [string]
}>()

const resultText = computed(() => {
  if (result.value === null) return '尚未请求'
  try {
    return JSON.stringify(result.value, null, 2)
  } catch (e) {
    return String(result.value)
  }
})

const handleLogin = async () => {
  if (!username.value || !password.value) {
    actionStatus.value = '请输入用户名和密码'
    emit('status', '请输入凭据')
    return
  }

  loading.value = true
  actionStatus.value = '请求 /auth/login'
  emit('status', '登录中...')
  result.value = '登录中...'
  try {
    const res = await fetch('/api/auth/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      credentials: 'include',
      body: JSON.stringify({ username: username.value, password: password.value, loginType: 'ADMIN' })
    })
    const data = await res.json()
    const payload = (data as any)?.data ?? data
    const accessToken = payload?.accessToken
    const refreshToken = payload?.refreshToken
    const user = payload?.user

    if (!accessToken) {
      throw new Error(payload?.message || '未获取到 accessToken')
    }

    localStorage.setItem('accessToken', accessToken)
    if (refreshToken) localStorage.setItem('refreshToken', refreshToken)
    if (user) localStorage.setItem('userInfo', JSON.stringify(user))

    result.value = data
    actionStatus.value = '登录成功'
    emit('status', '已登录')
    emit('logged-in')
  } catch (error: any) {
    result.value = error?.message || '未知错误'
    actionStatus.value = '登录失败'
    emit('status', '登录失败')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.form {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin: 12px 0;
}

input {
  width: 100%;
  padding: 8px 10px;
  border: 1px solid var(--border);
  border-radius: 6px;
  font-size: 14px;
}

label {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 14px;
}

button {
  align-self: flex-start;
}

h2 {
  margin: 0 0 12px;
  font-size: 16px;
}
</style>

