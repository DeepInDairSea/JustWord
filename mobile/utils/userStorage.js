/**
 * 用户存储工具
 * 管理用户名、密码、token等信息的存储
 */

const KEY_USERNAME_LIST = 'justword:username_list'
const KEY_PASSWORD_PREFIX = 'justword:password:'
const KEY_LAST_USERNAME = 'justword:last_username'
const KEY_USER_INFO_PREFIX = 'justword:user_info:'

/**
 * 获取所有历史用户名列表
 */
export const getUsernameList = () => {
  try {
    const data = uni.getStorageSync(KEY_USERNAME_LIST)
    return data ? JSON.parse(data) : []
  } catch (error) {
    console.error('获取用户名列表失败:', error)
    return []
  }
}

/**
 * 添加用户名到历史列表（如果不存在）
 */
export const addUsername = (username) => {
  if (!username) return
  
  try {
    const list = getUsernameList()
    if (!list.includes(username)) {
      list.push(username)
      uni.setStorageSync(KEY_USERNAME_LIST, JSON.stringify(list))
    }
    // 保存最后使用的用户名
    uni.setStorageSync(KEY_LAST_USERNAME, username)
  } catch (error) {
    console.error('添加用户名失败:', error)
  }
}

/**
 * 保存密码（加密存储）
 */
export const savePassword = (username, password) => {
  if (!username || !password) return
  
  try {
    // 简单加密：base64编码（实际项目中应该使用更强的加密方式）
    const encoded = btoa(unescape(encodeURIComponent(password)))
    uni.setStorageSync(`${KEY_PASSWORD_PREFIX}${username}`, encoded)
  } catch (error) {
    console.error('保存密码失败:', error)
  }
}

/**
 * 获取密码
 */
export const getPassword = (username) => {
  if (!username) return null
  
  try {
    const encoded = uni.getStorageSync(`${KEY_PASSWORD_PREFIX}${username}`)
    if (!encoded) return null
    
    // 解码
    const password = decodeURIComponent(escape(atob(encoded)))
    return password
  } catch (error) {
    console.error('获取密码失败:', error)
    return null
  }
}

/**
 * 删除密码
 */
export const deletePassword = (username) => {
  if (!username) return
  
  try {
    uni.removeStorageSync(`${KEY_PASSWORD_PREFIX}${username}`)
  } catch (error) {
    console.error('删除密码失败:', error)
  }
}

/**
 * 检查是否有保存的密码
 */
export const hasPassword = (username) => {
  if (!username) return false
  
  try {
    const encoded = uni.getStorageSync(`${KEY_PASSWORD_PREFIX}${username}`)
    return !!encoded
  } catch (error) {
    return false
  }
}

/**
 * 获取最后使用的用户名
 */
export const getLastUsername = () => {
  try {
    return uni.getStorageSync(KEY_LAST_USERNAME) || ''
  } catch (error) {
    return ''
  }
}

/**
 * 清除所有用户数据（用于退出登录）
 */
export const clearAllUserData = () => {
  try {
    // 清除密码列表（不清除用户名列表）
    const usernameList = getUsernameList()
    usernameList.forEach(username => {
      deletePassword(username)
    })
  } catch (error) {
    console.error('清除用户数据失败:', error)
  }
}

/**
 * 清除指定用户名的密码
 */
export const clearPasswordForUser = (username) => {
  deletePassword(username)
}

/**
 * 保存用户信息（包含头像等）
 */
export const saveUserInfo = (username, userInfo) => {
  if (!username || !userInfo) return
  
  try {
    const key = `${KEY_USER_INFO_PREFIX}${username}`
    uni.setStorageSync(key, JSON.stringify(userInfo))
  } catch (error) {
    console.error('保存用户信息失败:', error)
  }
}

/**
 * 获取用户信息
 */
export const getUserInfo = (username) => {
  if (!username) return null
  
  try {
    const key = `${KEY_USER_INFO_PREFIX}${username}`
    const data = uni.getStorageSync(key)
    return data ? JSON.parse(data) : null
  } catch (error) {
    console.error('获取用户信息失败:', error)
    return null
  }
}

/**
 * 获取所有历史用户的完整信息
 */
export const getAllUserInfos = () => {
  try {
    const usernameList = getUsernameList()
    return usernameList.map(username => {
      const userInfo = getUserInfo(username)
      return {
        username,
        password: getPassword(username),
        avatar: userInfo?.avatar || '/static/default-avatar.png',
        nickname: userInfo?.nickname || username,
        ...userInfo
      }
    }).filter(user => user !== null)
  } catch (error) {
    console.error('获取所有用户信息失败:', error)
    return []
  }
}

// ========== 基于用户ID的用户信息缓存（用于消息功能） ==========

const KEY_USER_CACHE_BY_ID_PREFIX = 'justword:user_cache_by_id:'
const KEY_USER_CACHE_IDS = 'justword:user_cache_ids'

/**
 * 保存用户信息到本地缓存（基于用户ID）
 * @param {String|Number} userId 用户ID
 * @param {Object} userInfo 用户信息 { id, username, nickname, avatar }
 */
export const saveUserInfoById = (userId, userInfo) => {
  if (!userId || !userInfo) return

  try {
    const key = `${KEY_USER_CACHE_BY_ID_PREFIX}${userId}`
    const cacheData = {
      id: userId,
      username: userInfo.username || '',
      nickname: userInfo.nickname || '',
      avatar: userInfo.avatar || '/static/default-avatar.png',
      updateTime: Date.now()
    }
    uni.setStorageSync(key, JSON.stringify(cacheData))

    // 记录缓存的用户ID列表
    const cachedIds = getCachedUserIds()
    if (!cachedIds.includes(String(userId))) {
      cachedIds.push(String(userId))
      uni.setStorageSync(KEY_USER_CACHE_IDS, JSON.stringify(cachedIds))
    }
  } catch (error) {
    console.error('保存用户信息缓存失败:', error)
  }
}

/**
 * 批量保存用户信息
 * @param {Array} users 用户信息数组
 */
export const batchSaveUserInfoById = (users) => {
  if (!Array.isArray(users)) return

  users.forEach(user => {
    if (user && user.id) {
      saveUserInfoById(user.id, user)
    }
  })
}

/**
 * 获取缓存的用户信息（基于用户ID）
 * @param {String|Number} userId 用户ID
 * @returns {Object|null} 用户信息 { id, username, nickname, avatar }
 */
export const getUserInfoById = (userId) => {
  if (!userId) return null

  try {
    const key = `${KEY_USER_CACHE_BY_ID_PREFIX}${userId}`
    const data = uni.getStorageSync(key)
    return data ? JSON.parse(data) : null
  } catch (error) {
    console.error('获取用户信息缓存失败:', error)
    return null
  }
}

/**
 * 批量获取缓存的用户信息
 * @param {Array} userIds 用户ID数组
 * @returns {Array} 用户信息数组
 */
export const batchGetUserInfoById = (userIds) => {
  if (!Array.isArray(userIds) || userIds.length === 0) return []

  const users = []
  const missingIds = []

  userIds.forEach(userId => {
    const user = getUserInfoById(userId)
    if (user) {
      users.push(user)
    } else {
      missingIds.push(userId)
    }
  })

  return { users, missingIds }
}

/**
 * 获取所有已缓存的用户ID列表
 * @returns {Array} 用户ID数组
 */
export const getCachedUserIds = () => {
  try {
    const data = uni.getStorageSync(KEY_USER_CACHE_IDS)
    return data ? JSON.parse(data) : []
  } catch (error) {
    console.error('获取缓存用户ID列表失败:', error)
    return []
  }
}

/**
 * 清除用户信息缓存
 * @param {String|Number} userId 用户ID，如果不提供则清除所有
 */
export const clearUserInfoCache = (userId = null) => {
  try {
    if (userId) {
      // 清除指定用户
      const key = `${KEY_USER_CACHE_BY_ID_PREFIX}${userId}`
      uni.removeStorageSync(key)

      // 从列表中移除
      const cachedIds = getCachedUserIds()
      const index = cachedIds.indexOf(String(userId))
      if (index >= 0) {
        cachedIds.splice(index, 1)
        uni.setStorageSync(KEY_USER_CACHE_IDS, JSON.stringify(cachedIds))
      }
    } else {
      // 清除所有缓存
      const cachedIds = getCachedUserIds()
      cachedIds.forEach(id => {
        const key = `${KEY_USER_CACHE_BY_ID_PREFIX}${id}`
        uni.removeStorageSync(key)
      })
      uni.removeStorageSync(KEY_USER_CACHE_IDS)
    }
  } catch (error) {
    console.error('清除用户信息缓存失败:', error)
  }
}

