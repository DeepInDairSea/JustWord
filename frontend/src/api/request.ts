import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken')
    if (token) {
      config.headers = config.headers || {}
      config.headers.Authorization = `Bearer ${token}`
    }

    // 补充所有后端可能读取的用户ID请求头，避免出现 null / 读取不到的情况
    try {
      const userStore = useUserStore()
      const userId = userStore.user?.id
      if (userId) {
        config.headers = config.headers || {}
        const h = config.headers as any
        // 消息模块 & 部分内容接口：user-id
        h['user-id'] = String(userId)
        // 用户、内容、点赞、收藏等模块：X-User-Id / user-Id
        h['X-User-Id'] = String(userId)
        h['user-Id'] = String(userId)
      }
    } catch {
      // 如果在非 Pinia 环境（极少数情况）失败，忽略即可
    }

    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const res = response.data
    
    // 如果响应数据没有code字段，直接返回（可能是直接返回数据的情况）
    if (res === undefined || res === null || typeof res !== 'object') {
      return response
    }
    
    // 如果有code字段，检查是否为成功
    if (res.code !== undefined) {
      if (res.code === 200 || res.code === 0) {
        return response
      } else {
        ElMessage.error(res.message || '请求失败')
        return Promise.reject(new Error(res.message || '请求失败'))
      }
    }
    
    // 没有code字段，直接返回（可能是直接返回数据的情况）
    return response
  },
  async (error) => {
    if (error.response) {
      const { status, data } = error.response
      
      if (status === 401) {
        // Token 过期，尝试刷新
        const refreshToken = localStorage.getItem('refreshToken')
        if (refreshToken) {
          try {
            const { useUserStore } = await import('@/stores/user')
            const userStore = useUserStore()
            await userStore.refreshTokenAction()
            // 重试原请求
            return request(error.config)
          } catch (refreshError) {
            // 刷新失败，跳转登录
            localStorage.removeItem('accessToken')
            localStorage.removeItem('refreshToken')
            router.push({ name: 'Login' })
          }
        } else {
          router.push({ name: 'Login' })
        }
      } else if (status === 403) {
        ElMessage.error('无权限访问')
      } else if (status === 429) {
        ElMessage.error('请求过于频繁，请稍后再试')
      } else {
        ElMessage.error(data?.message || '请求失败')
      }
    } else {
      ElMessage.error('网络错误，请检查网络连接')
    }
    
    return Promise.reject(error)
  }
)

export default request



