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
      // 保存完整的用户信息：userId、username、nickname、avatar
      uni.setStorageSync('userInfo', JSON.stringify(user.value))
      // 保存当前用户信息，用于消息存储工具获取当前用户ID
      uni.setStorageSync('justword:current_user', JSON.stringify(user.value))
      // 单独保存关键字段，方便快速访问
      uni.setStorageSync('justword:userId', user.value.id)
      uni.setStorageSync('justword:username', user.value.username)
      uni.setStorageSync('justword:nickname', user.value.nickname || user.value.username)
      uni.setStorageSync('justword:avatar', user.value.avatar || '/static/default-avatar.png')
    }
  }

  // 登录
  const login = async (username, password, role = 'USER', rememberPassword = false) => {
    try {
      const response = await authApi.login(username, password, role)
      const data = response.data?.data || response.data

      token.value = data.accessToken
      refreshToken.value = data.refreshToken
      user.value = data.user

      // 保存登录信息：token、userId、username、nickname、avatar、loginTime
      saveToStorage()
      
      // 保存登录时间
      uni.setStorageSync('justword:loginTime', Date.now())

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

      // 收到新token时覆盖旧值
      token.value = data.accessToken
      refreshToken.value = data.refreshToken

      saveToStorage()

      return { success: true, data }
    } catch (error) {
      console.error('刷新 token 失败:', error)
      // 收到401且刷新失败时，清除token并跳转登录页
      if (error.response?.statusCode === 401 || error.message?.includes('401')) {
        logout()
      }
      return { success: false, error: error.message }
    }
  }

  // 退出登录
  const logout = async (keepAccount = false) => {
    try {
      if (token.value) {
        await authApi.logout()
      }
    } catch (error) {
      console.warn('退出登录请求失败:', error)
    } finally {
      // 保存账号信息（如果用户选择记住账号）
      let savedUsername = null
      let savedAvatar = null
      if (keepAccount && user.value) {
        savedUsername = user.value.username
        savedAvatar = user.value.avatar
      }
      
      // 清除状态
      token.value = null
      refreshToken.value = null
      user.value = null

      // 清除token和会话数据
      uni.removeStorageSync('accessToken')
      uni.removeStorageSync('refreshToken')
      uni.removeStorageSync('userInfo')
      uni.removeStorageSync('justword:token')
      uni.removeStorageSync('justword:current_user')
      uni.removeStorageSync('justword:userId')
      uni.removeStorageSync('justword:username')
      uni.removeStorageSync('justword:nickname')
      uni.removeStorageSync('justword:avatar')
      uni.removeStorageSync('justword:loginTime')
      
      // 清除会话数据（消息相关）
      try {
        const { clearUserInfoCache } = await import('../utils/userStorage')
        clearUserInfoCache()
      } catch (e) {
        // 忽略错误
      }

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

      // 如果用户选择记住账号，保存username和avatar用于下次快速填充
      if (keepAccount && savedUsername) {
        uni.setStorageSync('justword:remembered_username', savedUsername)
        if (savedAvatar) {
          uni.setStorageSync('justword:remembered_avatar', savedAvatar)
        }
      } else {
        uni.removeStorageSync('justword:remembered_username')
        uni.removeStorageSync('justword:remembered_avatar')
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


