/**
 * 消息缓存管理 Composable
 * 使用 IndexedDB + localStorage 混合存储策略
 * 
 * 存储策略：
 * 1. IndexedDB：存储大量历史消息（支持离线访问、搜索）
 * 2. localStorage：存储最近的消息和会话列表（快速访问）
 * 3. 内存缓存：当前会话的消息（最快访问）
 */

import { ref, computed } from 'vue'
import type { Message, Conversation } from '@/api/message'

// IndexedDB 数据库配置
const DB_NAME = 'JustWordMessages'
const DB_VERSION = 1
const STORE_HALL_MESSAGES = 'hallMessages'
const STORE_PRIVATE_MESSAGES = 'privateMessages'
const STORE_CONVERSATIONS = 'conversations'

// localStorage 键名
const LS_KEY_RECENT_HALL = 'justword:recent:hall'
const LS_KEY_RECENT_CONVERSATIONS = 'justword:recent:conversations'
const LS_KEY_LAST_SYNC_TIME = 'justword:last:sync:time'

// 配置
const MAX_MEMORY_MESSAGES = 100 // 内存中最多保留的消息数
const MAX_LOCALSTORAGE_MESSAGES = 50 // localStorage 中最多保留的消息数
const MAX_INDEXEDDB_MESSAGES = 10000 // IndexedDB 中最多保留的消息数

// 消息缓存状态
const hallMessagesCache = ref<Message[]>([])
const privateMessagesCache = ref<Map<number, Message[]>>(new Map())
const conversationsCache = ref<Conversation[]>([])

let db: IDBDatabase | null = null

/**
 * 初始化 IndexedDB
 */
const initIndexedDB = (): Promise<IDBDatabase> => {
  return new Promise((resolve, reject) => {
    if (db) {
      resolve(db)
      return
    }

    const request = indexedDB.open(DB_NAME, DB_VERSION)

    request.onerror = () => {
      console.error('IndexedDB 打开失败:', request.error)
      reject(request.error)
    }

    request.onsuccess = () => {
      db = request.result
      resolve(db)
    }

    request.onupgradeneeded = (event) => {
      const db = (event.target as IDBOpenDBRequest).result

      // 创建大厅消息存储
      if (!db.objectStoreNames.contains(STORE_HALL_MESSAGES)) {
        const hallStore = db.createObjectStore(STORE_HALL_MESSAGES, { keyPath: 'id' })
        hallStore.createIndex('createTime', 'createTime', { unique: false })
        hallStore.createIndex('senderId', 'senderId', { unique: false })
      }

      // 创建私信消息存储
      if (!db.objectStoreNames.contains(STORE_PRIVATE_MESSAGES)) {
        const privateStore = db.createObjectStore(STORE_PRIVATE_MESSAGES, { keyPath: ['conversationId', 'id'] })
        privateStore.createIndex('conversationId', 'conversationId', { unique: false })
        privateStore.createIndex('createTime', 'createTime', { unique: false })
      }

      // 创建会话列表存储
      if (!db.objectStoreNames.contains(STORE_CONVERSATIONS)) {
        const convStore = db.createObjectStore(STORE_CONVERSATIONS, { keyPath: 'id' })
        convStore.createIndex('lastMessageTime', 'lastMessageTime', { unique: false })
      }
    }
  })
}

/**
 * 保存大厅消息到 IndexedDB
 */
const saveHallMessagesToIndexedDB = async (messages: Message[]) => {
  if (!db) {
    await initIndexedDB()
  }
  if (!db) return

  return new Promise<void>((resolve, reject) => {
    const transaction = db!.transaction([STORE_HALL_MESSAGES], 'readwrite')
    const store = transaction.objectStore(STORE_HALL_MESSAGES)

    // 批量保存消息
    messages.forEach(message => {
      store.put(message)
    })

    // 清理旧消息（只保留最新的 N 条）
    const index = store.index('createTime')
    const request = index.openCursor(null, 'prev')
    let count = 0

    request.onsuccess = (event) => {
      const cursor = (event.target as IDBRequest<IDBCursorWithValue>).result
      if (cursor) {
        count++
        if (count > MAX_INDEXEDDB_MESSAGES) {
          cursor.delete()
        }
        cursor.continue()
      } else {
        resolve()
      }
    }

    request.onerror = () => {
      reject(request.error)
    }
  })
}

/**
 * 从 IndexedDB 加载大厅消息
 */
const loadHallMessagesFromIndexedDB = async (limit = 100): Promise<Message[]> => {
  if (!db) {
    await initIndexedDB()
  }
  if (!db) return []

  return new Promise((resolve, reject) => {
    const transaction = db!.transaction([STORE_HALL_MESSAGES], 'readonly')
    const store = transaction.objectStore(STORE_HALL_MESSAGES)
    const index = store.index('createTime')
    const request = index.openCursor(null, 'prev')

    const messages: Message[] = []
    let count = 0

    request.onsuccess = (event) => {
      const cursor = (event.target as IDBRequest<IDBCursorWithValue>).result
      if (cursor && count < limit) {
        messages.push(cursor.value)
        count++
        cursor.continue()
      } else {
        // 按时间正序排列
        messages.reverse()
        resolve(messages)
      }
    }

    request.onerror = () => {
      reject(request.error)
    }
  })
}

/**
 * 保存私信消息到 IndexedDB
 */
const savePrivateMessagesToIndexedDB = async (conversationId: number, messages: Message[]) => {
  if (!db) {
    await initIndexedDB()
  }
  if (!db) return

  return new Promise<void>((resolve, reject) => {
    const transaction = db!.transaction([STORE_PRIVATE_MESSAGES], 'readwrite')
    const store = transaction.objectStore(STORE_PRIVATE_MESSAGES)

    // 为每条消息添加 conversationId
    const messagesWithConvId = messages.map(msg => ({
      ...msg,
      conversationId
    }))

    messagesWithConvId.forEach(message => {
      store.put(message)
    })

    // 清理旧消息
    const index = store.index('conversationId')
    const request = index.openCursor(IDBKeyRange.only(conversationId))
    let count = 0

    request.onsuccess = (event) => {
      const cursor = (event.target as IDBRequest<IDBCursorWithValue>).result
      if (cursor) {
        count++
        if (count > MAX_INDEXEDDB_MESSAGES) {
          cursor.delete()
        }
        cursor.continue()
      } else {
        resolve()
      }
    }

    request.onerror = () => {
      reject(request.error)
    }
  })
}

/**
 * 从 IndexedDB 加载私信消息
 */
const loadPrivateMessagesFromIndexedDB = async (conversationId: number, limit = 100): Promise<Message[]> => {
  if (!db) {
    await initIndexedDB()
  }
  if (!db) return []

  return new Promise((resolve, reject) => {
    const transaction = db!.transaction([STORE_PRIVATE_MESSAGES], 'readonly')
    const store = transaction.objectStore(STORE_PRIVATE_MESSAGES)
    const index = store.index('conversationId')
    const request = index.openCursor(IDBKeyRange.only(conversationId))

    const messages: Message[] = []
    let count = 0

    request.onsuccess = (event) => {
      const cursor = (event.target as IDBRequest<IDBCursorWithValue>).result
      if (cursor && count < limit) {
        messages.push(cursor.value)
        count++
        cursor.continue()
      } else {
        // 按时间正序排列
        messages.sort((a, b) => new Date(a.createTime).getTime() - new Date(b.createTime).getTime())
        resolve(messages)
      }
    }

    request.onerror = () => {
      reject(request.error)
    }
  })
}

/**
 * 保存到 localStorage（快速访问）
 */
const saveToLocalStorage = (key: string, data: any) => {
  try {
    const json = JSON.stringify(data)
    localStorage.setItem(key, json)
  } catch (e) {
    console.warn('保存到 localStorage 失败:', e)
  }
}

/**
 * 从 localStorage 加载
 */
const loadFromLocalStorage = <T>(key: string): T | null => {
  try {
    const json = localStorage.getItem(key)
    return json ? JSON.parse(json) : null
  } catch (e) {
    console.warn('从 localStorage 加载失败:', e)
    return null
  }
}

/**
 * 消息去重（基于 id 或 content + senderId + createTime）
 */
const deduplicateMessages = (messages: Message[]): Message[] => {
  const seen = new Set<string>()
  return messages.filter(msg => {
    // 如果有真实 ID，使用 ID 去重
    if (msg.id && msg.id > 0) {
      const key = `id:${msg.id}`
      if (seen.has(key)) return false
      seen.add(key)
      return true
    }
    // 否则使用内容 + 发送者 + 时间组合去重
    const key = `content:${msg.senderId}:${msg.content}:${msg.createTime}`
    if (seen.has(key)) return false
    seen.add(key)
    return true
  })
}

/**
 * 合并消息列表（新消息在前，旧消息在后）
 */
const mergeMessages = (oldMessages: Message[], newMessages: Message[]): Message[] => {
  const merged = [...oldMessages, ...newMessages]
  const deduplicated = deduplicateMessages(merged)
  // 按时间排序
  return deduplicated.sort((a, b) => 
    new Date(a.createTime).getTime() - new Date(b.createTime).getTime()
  )
}

/**
 * 大厅消息缓存管理
 */
export const useHallMessageCache = () => {
  /**
   * 添加大厅消息
   */
  const addHallMessage = async (message: Message) => {
    // 添加到内存缓存
    hallMessagesCache.value.push(message)
    
    // 限制内存缓存大小
    if (hallMessagesCache.value.length > MAX_MEMORY_MESSAGES) {
      hallMessagesCache.value = hallMessagesCache.value.slice(-MAX_MEMORY_MESSAGES)
    }

    // 异步保存到 IndexedDB
    saveHallMessagesToIndexedDB([message]).catch(err => {
      console.warn('保存大厅消息到 IndexedDB 失败:', err)
    })

    // 更新 localStorage（只保留最近的消息）
    const recentMessages = hallMessagesCache.value.slice(-MAX_LOCALSTORAGE_MESSAGES)
    saveToLocalStorage(LS_KEY_RECENT_HALL, recentMessages)
  }

  /**
   * 批量添加大厅消息
   */
  const addHallMessages = async (messages: Message[]) => {
    // 合并到内存缓存
    hallMessagesCache.value = mergeMessages(hallMessagesCache.value, messages)
    
    // 限制内存缓存大小
    if (hallMessagesCache.value.length > MAX_MEMORY_MESSAGES) {
      hallMessagesCache.value = hallMessagesCache.value.slice(-MAX_MEMORY_MESSAGES)
    }

    // 异步保存到 IndexedDB
    saveHallMessagesToIndexedDB(messages).catch(err => {
      console.warn('保存大厅消息到 IndexedDB 失败:', err)
    })

    // 更新 localStorage
    const recentMessages = hallMessagesCache.value.slice(-MAX_LOCALSTORAGE_MESSAGES)
    saveToLocalStorage(LS_KEY_RECENT_HALL, recentMessages)
  }

  /**
   * 从缓存加载大厅消息（优先从内存，然后 localStorage，最后 IndexedDB）
   */
  const loadHallMessages = async (): Promise<Message[]> => {
    // 1. 优先使用内存缓存
    if (hallMessagesCache.value.length > 0) {
      return hallMessagesCache.value
    }

    // 2. 尝试从 localStorage 加载
    const cached = loadFromLocalStorage<Message[]>(LS_KEY_RECENT_HALL)
    if (cached && cached.length > 0) {
      hallMessagesCache.value = cached
      return cached
    }

    // 3. 从 IndexedDB 加载
    try {
      const messages = await loadHallMessagesFromIndexedDB(MAX_MEMORY_MESSAGES)
      if (messages.length > 0) {
        hallMessagesCache.value = messages
        saveToLocalStorage(LS_KEY_RECENT_HALL, messages)
        return messages
      }
    } catch (err) {
      console.warn('从 IndexedDB 加载大厅消息失败:', err)
    }

    return []
  }

  /**
   * 清空大厅消息缓存
   */
  const clearHallMessages = () => {
    hallMessagesCache.value = []
    localStorage.removeItem(LS_KEY_RECENT_HALL)
    // IndexedDB 的清理由自动清理机制处理
  }

  /**
   * 获取内存中的大厅消息
   */
  const getHallMessages = computed(() => hallMessagesCache.value)

  return {
    addHallMessage,
    addHallMessages,
    loadHallMessages,
    clearHallMessages,
    getHallMessages
  }
}

/**
 * 私信消息缓存管理
 */
export const usePrivateMessageCache = () => {
  /**
   * 添加私信消息
   */
  const addPrivateMessage = async (otherUserId: number, message: Message) => {
    const conversationId = otherUserId
    const messages = privateMessagesCache.value.get(conversationId) || []
    messages.push(message)

    // 限制内存缓存大小
    if (messages.length > MAX_MEMORY_MESSAGES) {
      messages.splice(0, messages.length - MAX_MEMORY_MESSAGES)
    }

    privateMessagesCache.value.set(conversationId, messages)

    // 异步保存到 IndexedDB
    savePrivateMessagesToIndexedDB(conversationId, [message]).catch(err => {
      console.warn('保存私信消息到 IndexedDB 失败:', err)
    })
  }

  /**
   * 批量添加私信消息
   */
  const addPrivateMessages = async (otherUserId: number, newMessages: Message[]) => {
    const conversationId = otherUserId
    const oldMessages = privateMessagesCache.value.get(conversationId) || []
    const merged = mergeMessages(oldMessages, newMessages)

    // 限制内存缓存大小
    const messages = merged.length > MAX_MEMORY_MESSAGES
      ? merged.slice(-MAX_MEMORY_MESSAGES)
      : merged

    privateMessagesCache.value.set(conversationId, messages)

    // 异步保存到 IndexedDB
    savePrivateMessagesToIndexedDB(conversationId, newMessages).catch(err => {
      console.warn('保存私信消息到 IndexedDB 失败:', err)
    })
  }

  /**
   * 从缓存加载私信消息
   */
  const loadPrivateMessages = async (otherUserId: number): Promise<Message[]> => {
    const conversationId = otherUserId

    // 1. 优先使用内存缓存
    const cached = privateMessagesCache.value.get(conversationId)
    if (cached && cached.length > 0) {
      return cached
    }

    // 2. 从 IndexedDB 加载
    try {
      const messages = await loadPrivateMessagesFromIndexedDB(conversationId, MAX_MEMORY_MESSAGES)
      if (messages.length > 0) {
        privateMessagesCache.value.set(conversationId, messages)
        return messages
      }
    } catch (err) {
      console.warn('从 IndexedDB 加载私信消息失败:', err)
    }

    return []
  }

  /**
   * 清空指定会话的私信缓存
   */
  const clearPrivateMessages = (otherUserId: number) => {
    const conversationId = otherUserId
    privateMessagesCache.value.delete(conversationId)
  }

  /**
   * 获取指定会话的内存消息
   */
  const getPrivateMessages = (otherUserId: number) => {
    return computed(() => privateMessagesCache.value.get(otherUserId) || [])
  }

  return {
    addPrivateMessage,
    addPrivateMessages,
    loadPrivateMessages,
    clearPrivateMessages,
    getPrivateMessages
  }
}

/**
 * 会话列表缓存管理
 */
export const useConversationCache = () => {
  /**
   * 保存会话列表
   */
  const saveConversations = (conversations: Conversation[]) => {
    conversationsCache.value = conversations
    saveToLocalStorage(LS_KEY_RECENT_CONVERSATIONS, conversations)
  }

  /**
   * 加载会话列表
   */
  const loadConversations = (): Conversation[] => {
    // 优先使用内存缓存
    if (conversationsCache.value.length > 0) {
      return conversationsCache.value
    }

    // 从 localStorage 加载
    const cached = loadFromLocalStorage<Conversation[]>(LS_KEY_RECENT_CONVERSATIONS)
    if (cached) {
      conversationsCache.value = cached
      return cached
    }

    return []
  }

  /**
   * 获取会话列表
   */
  const getConversations = computed(() => conversationsCache.value)

  return {
    saveConversations,
    loadConversations,
    getConversations
  }
}

/**
 * 初始化消息缓存系统
 */
export const initMessageCache = async () => {
  try {
    await initIndexedDB()
    console.log('消息缓存系统初始化成功')
  } catch (err) {
    console.warn('消息缓存系统初始化失败，将使用内存缓存:', err)
  }
}

