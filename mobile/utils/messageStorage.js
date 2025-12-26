/**
 * 消息存储工具
 * 每天一个JSON文件存储消息，每个会话一个文档
 * 使用uni-app的本地存储API实现
 */

import { generateConversationId } from './conversationStorage'

const STORAGE_PREFIX = 'justword:messages:'

/**
 * 获取当前登录用户ID
 * @returns {String|Number|null} 当前用户ID
 */
const getCurrentUserId = () => {
  try {
    // 从本地存储获取当前用户ID
    const userInfo = uni.getStorageSync('justword:current_user')
    if (userInfo) {
      const user = typeof userInfo === 'string' ? JSON.parse(userInfo) : userInfo
      return user?.id || null
    }
    return null
  } catch (error) {
    console.error('获取当前用户ID失败:', error)
    return null
  }
}

/**
 * 获取日期字符串（YYYY-MM-DD）
 * @param {Date} date 日期对象，默认为今天
 * @returns {String} 日期字符串
 */
const getDateString = (date = new Date()) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

/**
 * 获取会话消息存储key（包含当前登录用户ID）
 * @param {String} conversationId 会话ID
 * @param {String|Number} currentUserId 当前登录用户ID
 * @param {String} dateString 日期字符串，默认为今天
 * @returns {String} 存储key
 */
const getConversationMessageKey = (conversationId, currentUserId, dateString = getDateString()) => {
  if (!currentUserId) {
    currentUserId = getCurrentUserId()
  }
  if (!currentUserId) {
    throw new Error('无法获取当前登录用户ID，请先登录')
  }
  return `${STORAGE_PREFIX}${currentUserId}:${dateString}:${conversationId}`
}

/**
 * 读取会话消息文件
 * @param {String} conversationId 会话ID
 * @param {String|Number} currentUserId 当前登录用户ID（可选，不提供则自动获取）
 * @param {String} dateString 日期字符串，默认为今天
 * @returns {Object|null} 消息数据，格式：{ currentUserId, userId1, userId2, messages: [] }
 */
export const readConversationMessages = (conversationId, currentUserId = null, dateString = getDateString()) => {
  if (!conversationId) return null

  try {
    if (!currentUserId) {
      currentUserId = getCurrentUserId()
    }
    if (!currentUserId) {
      console.warn('无法获取当前登录用户ID，跳过读取消息')
      return null
    }
    
    const key = getConversationMessageKey(conversationId, currentUserId, dateString)
    const data = uni.getStorageSync(key)
    if (!data) return null
    
    const conversationData = JSON.parse(data)
    // 验证是否是当前用户的消息
    if (conversationData.currentUserId && conversationData.currentUserId !== String(currentUserId)) {
      console.warn('消息数据不属于当前登录用户，跳过读取')
      return null
    }
    return conversationData
  } catch (error) {
    console.error('读取消息文件失败:', error)
    return null
  }
}

/**
 * 保存消息到文件
 * @param {String} userId1 用户1的ID
 * @param {String} userId2 用户2的ID
 * @param {Object} message 消息对象
 * @param {String} message.senderId 发送者ID
 * @param {String} message.content 消息内容
 * @param {Number} message.createTime 发送时间（时间戳）
 * @param {Boolean} message.read 是否已读
 * @param {String|Number} currentUserId 当前登录用户ID（可选，不提供则自动获取）
 * @param {String} dateString 日期字符串，默认为今天
 */
export const saveMessage = (userId1, userId2, message, currentUserId = null, dateString = getDateString()) => {
  if (!userId1 || !userId2 || !message) return

  try {
    if (!currentUserId) {
      currentUserId = getCurrentUserId()
    }
    if (!currentUserId) {
      throw new Error('无法获取当前登录用户ID，请先登录')
    }
    
    const conversationId = generateConversationId(userId1, userId2)
    const key = getConversationMessageKey(conversationId, currentUserId, dateString)
    
    // 读取现有消息
    let conversationData = readConversationMessages(conversationId, currentUserId, dateString)
    
    if (!conversationData) {
      // 创建新的会话数据，包含当前登录用户ID
      conversationData = {
        currentUserId: String(currentUserId),
        userId1: String(userId1),
        userId2: String(userId2),
        messages: []
      }
    }
    
    // 验证会话数据属于当前用户
    if (conversationData.currentUserId && conversationData.currentUserId !== String(currentUserId)) {
      throw new Error('会话数据不属于当前登录用户')
    }
    
    // 确保包含当前用户ID
    conversationData.currentUserId = String(currentUserId)
    
    // 添加新消息
    conversationData.messages.push({
      senderId: String(message.senderId),
      content: message.content,
      createTime: message.createTime || Date.now(),
      read: message.read !== undefined ? message.read : false,
      messageType: message.messageType || 'text'
    })
    
    // 保存到本地存储
    uni.setStorageSync(key, JSON.stringify(conversationData))
    
    // 更新索引（包含用户ID）
    const indexKey = `${STORAGE_PREFIX}index:${currentUserId}`
    let index = []
    try {
      const indexData = uni.getStorageSync(indexKey)
      index = indexData ? JSON.parse(indexData) : []
    } catch (e) {
      index = []
    }
    if (!index.includes(key)) {
      index.push(key)
      uni.setStorageSync(indexKey, JSON.stringify(index))
    }
    
    return conversationData
  } catch (error) {
    console.error('保存消息失败:', error)
    throw error
  }
}

/**
 * 获取会话的所有消息（跨日期）
 * @param {String} userId1 用户1的ID
 * @param {String} userId2 用户2的ID
 * @param {String|Number} currentUserId 当前登录用户ID（可选，不提供则自动获取）
 * @param {Number} days 查询最近多少天，默认为30天
 * @returns {Array} 消息列表
 */
export const getAllConversationMessages = (userId1, userId2, currentUserId = null, days = 30) => {
  if (!userId1 || !userId2) return []

  try {
    if (!currentUserId) {
      currentUserId = getCurrentUserId()
    }
    if (!currentUserId) {
      console.warn('无法获取当前登录用户ID，返回空消息列表')
      return []
    }
    
    const conversationId = generateConversationId(userId1, userId2)
    const messages = []
    const today = new Date()
    
    // 从今天往前查询指定天数
    for (let i = 0; i < days; i++) {
      const date = new Date(today)
      date.setDate(date.getDate() - i)
      const dateString = getDateString(date)
      
      const conversationData = readConversationMessages(conversationId, currentUserId, dateString)
      if (conversationData && conversationData.messages) {
        messages.push(...conversationData.messages)
      }
    }
    
    // 按时间排序
    messages.sort((a, b) => a.createTime - b.createTime)
    
    return messages
  } catch (error) {
    console.error('获取所有消息失败:', error)
    return []
  }
}

/**
 * 标记消息为已读
 * @param {String} userId1 用户1的ID
 * @param {String} userId2 用户2的ID
 * @param {Number} messageTime 消息时间戳
 * @param {String|Number} currentUserId 当前登录用户ID（可选，不提供则自动获取）
 * @param {String} dateString 日期字符串，默认为今天
 */
export const markMessageAsRead = (userId1, userId2, messageTime, currentUserId = null, dateString = getDateString()) => {
  if (!userId1 || !userId2 || !messageTime) return

  try {
    if (!currentUserId) {
      currentUserId = getCurrentUserId()
    }
    if (!currentUserId) {
      console.warn('无法获取当前登录用户ID，跳过标记已读')
      return
    }
    
    const conversationId = generateConversationId(userId1, userId2)
    const key = getConversationMessageKey(conversationId, currentUserId, dateString)
    
    const conversationData = readConversationMessages(conversationId, currentUserId, dateString)
    if (!conversationData) return
    
    // 查找并更新消息
    const message = conversationData.messages.find(m => m.createTime === messageTime)
    if (message) {
      message.read = true
      
      // 保存回本地存储
      uni.setStorageSync(key, JSON.stringify(conversationData))
    }
  } catch (error) {
    console.error('标记消息已读失败:', error)
  }
}

/**
 * 批量标记消息为已读
 * @param {String} userId1 用户1的ID
 * @param {String} userId2 用户2的ID
 * @param {Number} beforeTime 在此时间之前的消息都标记为已读
 * @param {String|Number} currentUserId 当前登录用户ID（可选，不提供则自动获取）
 */
export const markMessagesAsReadBefore = (userId1, userId2, beforeTime, currentUserId = null) => {
  if (!userId1 || !userId2 || !beforeTime) return

  try {
    if (!currentUserId) {
      currentUserId = getCurrentUserId()
    }
    if (!currentUserId) {
      console.warn('无法获取当前登录用户ID，跳过批量标记已读')
      return
    }
    
    const conversationId = generateConversationId(userId1, userId2)
    const today = new Date()
    const days = 30 // 查询最近30天
    
    for (let i = 0; i < days; i++) {
      const date = new Date(today)
      date.setDate(date.getDate() - i)
      const dateString = getDateString(date)
      
      const conversationData = readConversationMessages(conversationId, currentUserId, dateString)
      if (!conversationData) continue
      
      let updated = false
      conversationData.messages.forEach(message => {
        if (message.createTime <= beforeTime && !message.read) {
          message.read = true
          updated = true
        }
      })
      
      if (updated) {
        const key = getConversationMessageKey(conversationId, currentUserId, dateString)
        uni.setStorageSync(key, JSON.stringify(conversationData))
      }
    }
  } catch (error) {
    console.error('批量标记消息已读失败:', error)
  }
}

/**
 * 清理旧的消息数据（可选，用于释放存储空间）
 * @param {String|Number} currentUserId 当前登录用户ID（可选，不提供则自动获取）
 * @param {Number} keepDays 保留最近多少天的数据，默认为90天
 */
export const cleanOldMessages = (currentUserId = null, keepDays = 90) => {
  try {
    if (!currentUserId) {
      currentUserId = getCurrentUserId()
    }
    if (!currentUserId) {
      console.warn('无法获取当前登录用户ID，跳过清理旧消息')
      return
    }
    
    const today = new Date()
    
    // 获取当前用户的索引
    const indexKey = `${STORAGE_PREFIX}index:${currentUserId}`
    let index = []
    
    try {
      const indexData = uni.getStorageSync(indexKey)
      index = indexData ? JSON.parse(indexData) : []
    } catch (e) {
      index = []
    }
    
    // 清理超过保留天数的数据
    const cutoffDate = new Date(today)
    cutoffDate.setDate(cutoffDate.getDate() - keepDays)
    
    const newIndex = []
    index.forEach(key => {
      if (key.startsWith(`${STORAGE_PREFIX}${currentUserId}:`)) {
        // 提取日期（格式：prefix:userId:date:conversationId）
        const parts = key.split(':')
        if (parts.length >= 3) {
          const datePart = parts[2] // 日期部分
          const [year, month, day] = datePart.split('-').map(Number)
          const keyDate = new Date(year, month - 1, day)
          
          if (keyDate >= cutoffDate) {
            newIndex.push(key)
          } else {
            // 删除旧数据
            try {
              uni.removeStorageSync(key)
            } catch (e) {
              console.warn('删除旧消息失败:', key, e)
            }
          }
        }
      }
    })
    
    // 更新索引
    uni.setStorageSync(indexKey, JSON.stringify(newIndex))
  } catch (error) {
    console.error('清理旧消息失败:', error)
  }
}
