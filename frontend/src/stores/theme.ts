import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

export const useThemeStore = defineStore('theme', () => {
  // 从 localStorage 读取主题设置
  // 如果没有设置过，默认为明亮模式（light）
  const savedTheme = localStorage.getItem('theme')
  const isDark = ref<boolean>(savedTheme === 'dark')
  
  // 应用主题到 DOM
  const applyTheme = (dark: boolean) => {
    if (dark) {
      document.documentElement.removeAttribute('data-theme')
      localStorage.setItem('theme', 'dark')
    } else {
      document.documentElement.setAttribute('data-theme', 'light')
      localStorage.setItem('theme', 'light')
    }
  }
  
  // 切换主题
  const toggleTheme = () => {
    isDark.value = !isDark.value
    applyTheme(isDark.value)
  }
  
  // 设置主题
  const setTheme = (dark: boolean) => {
    isDark.value = dark
    applyTheme(dark)
  }
  
  // 初始化时立即应用主题
  applyTheme(isDark.value)
  
  return {
    isDark,
    toggleTheme,
    setTheme
  }
})

