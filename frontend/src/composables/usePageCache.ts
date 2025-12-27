import { ref } from 'vue'

/**
 * 页面数据缓存 Composable
 * 用于在页面切换时保持数据，避免重复加载
 */

interface PageCache<T> {
  data: T
  timestamp: number
  hasNew: boolean
}

const cacheMap = new Map<string, PageCache<any>>()

export function usePageCache<T>(key: string, ttl: number = 5 * 60 * 1000) {
  const hasCache = () => {
    const cache = cacheMap.get(key)
    if (!cache) return false
    
    // 检查缓存是否过期
    const now = Date.now()
    if (now - cache.timestamp > ttl) {
      cacheMap.delete(key)
      return false
    }
    
    return true
  }
  
  const getCache = (): T | null => {
    if (!hasCache()) return null
    return cacheMap.get(key)!.data
  }
  
  const setCache = (data: T) => {
    cacheMap.set(key, {
      data,
      timestamp: Date.now(),
      hasNew: false
    })
  }
  
  const markHasNew = () => {
    const cache = cacheMap.get(key)
    if (cache) {
      cache.hasNew = true
    }
  }
  
  const clearHasNew = () => {
    const cache = cacheMap.get(key)
    if (cache) {
      cache.hasNew = false
    }
  }
  
  const hasNewContent = (): boolean => {
    const cache = cacheMap.get(key)
    return cache?.hasNew || false
  }
  
  const clearCache = () => {
    cacheMap.delete(key)
  }
  
  return {
    hasCache,
    getCache,
    setCache,
    markHasNew,
    clearHasNew,
    hasNewContent,
    clearCache
  }
}










