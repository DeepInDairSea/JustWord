/**
 * 用户状态管理
 * 使用 Pinia
 */

import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { authApi, userApi } from '../api/request'

export const useUserStore = defineStore('user', () => {
  // 状态
  const token = ref(uni.getStorageSync('accessToken') || null)
  const refreshToken = ref(uni.getStorageSync('refreshToken') || null)
  const user = ref(JSON.parse(uni.getStorageSync('userInfo') || 'null'))

  // 计算属性
  const isLoggedIn = computed(() => !!token.value)

  // 从本地存储加载用户信息
  const loadUserFromStorage = () => {
    try {
      const userStr = uni.getStorageSync('userInfo')
      if (userStr) {
        return JSON.parse(userStr)
      }
    } catch (e) {
      console.warn('加载用户信息失败:', e)
    }
    return null
  }

  // 保存到本地存储
  const saveToStorage = () => {
    if (token.value) {
      uni.setStorageSync('accessToken', token.value)
      uni.setStorageSync('justword:token', token.value) // 用于 WebSocket
    }
    if (refreshToken.value) {
      uni.setStorageSync('refreshToken', refreshToken.value)
    }
    if (user.value) {
      uni.setStorageSync('userInfo', JSON.stringify(user.value))
      // 保存当前用户信息，用于消息存储工具获取当前用户ID
      uni.setStorageSync('justword:current_user', JSON.stringify(user.value))
    }
  }

  // 登录
  const login = async (username, password, role = 'USER') => {
    try {
      const response = await authApi.login(username, password, role)
      const data = response.data?.data || response.data

      token.value = data.accessToken
      refreshToken.value = data.refreshToken
      user.value = data.user

      saveToStorage()

      return { success: true, data }
    } catch (error) {
      console.error('登录失败:', error)
      return { success: false, error: error.message || '登录失败' }
    }
  }

  // 注册
  const register = async (username, password, nickname) => {
    try {
      await authApi.register(username, password, nickname)
      return { success: true }
    } catch (error) {
      console.error('注册失败:', error)
      return { success: false, error: error.message || '注册失败' }
    }
  }

  // 刷新用户信息
  const fetchUserInfo = async () => {
    try {
      const response = await userApi.getUserInfo()
      const data = response.data?.data || response.data
      user.value = data
      saveToStorage()
      return { success: true, data }
    } catch (error) {
      console.error('获取用户信息失败:', error)
      return { success: false, error: error.message }
    }
  }

  // 刷新 token
  const refreshTokenAction = async () => {
    if (!refreshToken.value) {
      return { success: false, error: '没有刷新令牌' }
    }

    try {
      const response = await authApi.refreshToken(refreshToken.value)
      const data = response.data?.data || response.data

      token.value = data.accessToken
      refreshToken.value = data.refreshToken

      saveToStorage()

      return { success: true, data }
    } catch (error) {
      console.error('刷新 token 失败:', error)
      // 刷新失败，清除登录状态
      logout()
      return { success: false, error: error.message }
    }
  }

  // 退出登录
  const logout = async () => {
    try {
      if (token.value) {
        await authApi.logout()
      }
    } catch (error) {
      console.warn('退出登录请求失败:', error)
    } finally {
      // 清除状态
      token.value = null
      refreshToken.value = null
      user.value = null

      // 清除本地存储
      uni.removeStorageSync('accessToken')
      uni.removeStorageSync('refreshToken')
      uni.removeStorageSync('userInfo')
      uni.removeStorageSync('justword:token')
      uni.removeStorageSync('justword:current_user')

      // 断开 WebSocket
      try {
        // 动态导入，避免循环依赖
        import('../utils/websocket').then(({ disconnect }) => {
          disconnect()
        }).catch(() => {
          // 忽略错误
        })
      } catch (e) {
        // 忽略错误
      }

      // 跳转到登录页
      uni.reLaunch({
        url: '/pages/login/login'
      })
    }
  }

  // 更新用户信息
  const updateUser = (userData) => {
    user.value = { ...user.value, ...userData }
    saveToStorage()
  }

  return {
    // 状态
    token,
    refreshToken,
    user,
    // 计算属性
    isLoggedIn,
    // 方法
    login,
    register,
    fetchUserInfo,
    refreshTokenAction,
    logout,
    updateUser
  }
})


