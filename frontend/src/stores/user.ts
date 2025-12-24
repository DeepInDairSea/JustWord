import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, register, refreshToken, logout } from '@/api/auth'
import { getUserInfo } from '@/api/user'
import type { User } from '@/types/user'

export const useUserStore = defineStore('user', () => {
  // 从localStorage加载token和用户信息
  const token = ref<string | null>(localStorage.getItem('accessToken'))
  const refreshTokenValue = ref<string | null>(localStorage.getItem('refreshToken'))
  
  // 从localStorage加载用户信息
  const loadUserFromStorage = (): User | null => {
    const userStr = localStorage.getItem('userInfo')
    if (userStr) {
      try {
        return JSON.parse(userStr)
      } catch {
        return null
      }
    }
    return null
  }
  
  const user = ref<User | null>(loadUserFromStorage())
  
  const isLoggedIn = computed(() => !!token.value)
  
  async function loginAction(username: string, password: string) {
    const response = await login(username, password, 'USER')
    const data = (response.data as any)?.data ?? response.data
    token.value = data.accessToken
    refreshTokenValue.value = data.refreshToken
    user.value = data.user
    
    // 保存到localStorage
    if (token.value) {
      localStorage.setItem('accessToken', token.value)
    }
    if (refreshTokenValue.value) {
      localStorage.setItem('refreshToken', refreshTokenValue.value)
    }
    if (user.value) {
      localStorage.setItem('userInfo', JSON.stringify(user.value))
    }
  }
  
  async function registerAction(username: string, password: string, nickname?: string) {
    await register(username, password, nickname)
  }
  
  async function fetchUserInfo() {
    if (token.value) {
      const response = await getUserInfo()
      user.value = (response.data as any)?.data ?? response.data
      // 更新localStorage中的用户信息
      if (user.value) {
        localStorage.setItem('userInfo', JSON.stringify(user.value))
      }
    }
  }
  
  async function logoutAction() {
    if (token.value) {
      try {
        await logout()
      } catch (error) {
        console.error('登出失败:', error)
      }
    }
    
    token.value = null
    refreshTokenValue.value = null
    user.value = null
    
    // 清除所有登录相关的localStorage信息
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('userInfo')
  }
  
  async function refreshTokenAction() {
    if (!refreshTokenValue.value) {
      throw new Error('没有刷新令牌')
    }
    
    const response = await refreshToken(refreshTokenValue.value)
    const data = (response.data as any)?.data ?? response.data
    token.value = data.accessToken
    if (token.value) {
      localStorage.setItem('accessToken', token.value)
    }
  }
  
  return {
    token,
    refreshTokenValue,
    user,
    isLoggedIn,
    loginAction,
    registerAction,
    fetchUserInfo,
    logoutAction,
    refreshTokenAction
  }
})

