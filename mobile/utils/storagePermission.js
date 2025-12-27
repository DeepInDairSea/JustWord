/**
 * 存储权限检查工具
 * UniApp的uni.setStorageSync使用的是应用私有存储，不需要文件权限
 * 但为了更好的用户体验，我们可以检查存储是否可用
 */

/**
 * 检查存储是否可用
 */
export const checkStorageAvailable = () => {
  try {
    const testKey = '__storage_test__'
    const testValue = 'test'
    uni.setStorageSync(testKey, testValue)
    const result = uni.getStorageSync(testKey)
    uni.removeStorageSync(testKey)
    return result === testValue
  } catch (error) {
    console.error('存储检查失败:', error)
    return false
  }
}

/**
 * 获取存储信息
 */
export const getStorageInfo = () => {
  try {
    const info = uni.getStorageInfoSync()
    return {
      keys: info.keys || [],
      currentSize: info.currentSize || 0,
      limitSize: info.limitSize || 0,
      available: true
    }
  } catch (error) {
    console.error('获取存储信息失败:', error)
    return {
      keys: [],
      currentSize: 0,
      limitSize: 0,
      available: false,
      error: error.message || error
    }
  }
}

/**
 * 清理存储空间（如果存储空间不足）
 */
export const clearStorageIfNeeded = () => {
  try {
    const info = getStorageInfo()
    // 如果存储使用率超过80%，清理过期数据
    if (info.limitSize > 0 && info.currentSize / info.limitSize > 0.8) {
      console.warn('存储空间使用率超过80%，建议清理过期数据')
      // 这里可以调用清理过期消息的逻辑
      return true
    }
    return false
  } catch (error) {
    console.error('检查存储空间失败:', error)
    return false
  }
}








