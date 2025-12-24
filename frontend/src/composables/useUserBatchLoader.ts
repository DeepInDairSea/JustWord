import { reactive, nextTick } from 'vue'
import { batchGetUserProfiles } from '@/api/user'
import type { User } from '@/types/user'

/**
 * 用户批量查询管理器
 * 统一收集需要查询的用户 ID，在合适的时机批量请求，避免多次单独请求
 */
const STORAGE_KEY = 'userProfileCache'

const userProfileCache = reactive<Record<number, User>>({})
const pendingUserIds = new Set<number>()
let batchTimer: ReturnType<typeof setTimeout> | null = null

const persistCache = () => {
  try {
    const payload = Object.values(userProfileCache).map((u) => ({
      id: u.id,
      username: u.username,
      nickname: u.nickname,
      avatar: u.avatar,
      email: u.email,
      bio: u.bio,
      createTime: u.createTime,
      updateTime: u.updateTime,
      isFollowing: u.isFollowing
    }))
    localStorage.setItem(STORAGE_KEY, JSON.stringify(payload))
  } catch (e) {
    console.warn('保存用户缓存到 localStorage 失败', e)
  }
}

const loadCacheFromStorage = () => {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    if (!raw) return
    const arr = JSON.parse(raw)
    if (Array.isArray(arr)) {
      arr.forEach((u: User) => {
        if (u && u.id) {
          userProfileCache[u.id] = u
        }
      })
    }
  } catch (e) {
    console.warn('读取用户缓存 localStorage 失败', e)
  }
}

// 初始化预热缓存
loadCacheFromStorage()

/**
 * 批量加载用户信息的 composable
 */
export function useUserBatchLoader() {
  /**
   * 添加需要查询的用户 ID
   * @param userIds 用户 ID 数组
   */
  const addUsers = (userIds: number[]) => {
    if (!userIds || userIds.length === 0) return

    let hasNewUser = false
    for (const id of userIds) {
      if (id && !userProfileCache[id] && !pendingUserIds.has(id)) {
        pendingUserIds.add(id)
        hasNewUser = true
      }
    }

    if (hasNewUser) {
      // 使用防抖，在下一个 tick 批量请求
      scheduleBatchLoad()
    }
  }

  /**
   * 获取单个用户信息（从缓存）
   */
  const getUser = (userId: number | null | undefined): User | null => {
    if (!userId) return null
    return userProfileCache[userId] || null
  }

  /**
   * 获取多个用户信息（从缓存）
   */
  const getUsers = (userIds: number[]): User[] => {
    return userIds
      .map(id => userProfileCache[id])
      .filter((user): user is User => user !== undefined)
  }

  /**
   * 检查用户是否已加载
   */
  const isUserLoaded = (userId: number | null | undefined): boolean => {
    if (!userId) return false
    return !!userProfileCache[userId]
  }

  /**
   * 清除缓存
   */
  const clearCache = () => {
    Object.keys(userProfileCache).forEach(key => {
      delete userProfileCache[Number(key)]
    })
    pendingUserIds.clear()
    persistCache()
  }

  /**
   * 写入/更新单个用户并持久化
   */
  const upsertUser = (user: User) => {
    if (!user?.id) return
    userProfileCache[user.id] = { ...userProfileCache[user.id], ...user }
    persistCache()
  }

  /**
   * 仅更新关注状态并持久化
   */
  const updateFollowStatus = (userId: number, isFollowing: boolean) => {
    if (!userId) return
    const existing = userProfileCache[userId] || ({ id: userId } as User)
    // 替换为新对象以确保响应式更新到处生效
    userProfileCache[userId] = { ...existing, isFollowing }
    persistCache()
  }

  /**
   * 手动触发批量加载（立即）
   */
  const loadBatch = async () => {
    if (pendingUserIds.size === 0) return

    const idsToLoad = Array.from(pendingUserIds)
    pendingUserIds.clear()

    if (idsToLoad.length === 0) return

    try {
      const resp = await batchGetUserProfiles(idsToLoad)
      const data: any = resp.data?.data ?? resp.data
      if (Array.isArray(data)) {
        data.forEach((user: User) => {
          if (user && user.id) {
            userProfileCache[user.id] = user
          }
        })
        persistCache()
      }
    } catch (error) {
      console.error('批量加载用户信息失败:', error)
      // 失败时不将 ID 放回 pending，避免无限重试
    }
  }

  /**
   * 调度批量加载（防抖）
   */
  const scheduleBatchLoad = () => {
    if (batchTimer) {
      clearTimeout(batchTimer)
    }
    batchTimer = setTimeout(() => {
      nextTick(() => {
        loadBatch()
      })
    }, 50) // 50ms 防抖，合并短时间内多次请求
  }

  return {
    addUsers,
    getUser,
    getUsers,
    isUserLoaded,
    clearCache,
    upsertUser,
    updateFollowStatus,
    loadBatch, // 暴露手动触发方法
    userProfileCache // 暴露缓存，供外部直接访问
  }
}

/**
 * 全局单例，所有组件共享同一个缓存
 */
export const globalUserBatchLoader = useUserBatchLoader()









