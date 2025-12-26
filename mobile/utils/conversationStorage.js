/**
 * 会话存储工具
 * 管理会话信息的本地存储，包括逻辑删除状态
 */

const KEY_CONVERSATIONS = 'justword:conversations'
const KEY_CONVERSATION_PREFIX = 'justword:conversation:'

/**
 * 获取所有会话信息
 * @returns {Array} 会话列表
 */
export const getAllConversations = () => {
  try {
    const data = uni.getStorageSync(KEY_CONVERSATIONS)
    return data ? JSON.parse(data) : []
  } catch (error) {
    console.error('获取会话列表失败:', error)
    return []
  }
}

/**
 * 保存会话信息
 * @param {Object} conversation 会话信息
 * @param {String} conversation.id 会话ID（通常是两个用户ID的组合，如 "userId1_userId2"）
 * @param {String} conversation.userId1 用户1的ID
 * @param {String} conversation.userId2 用户2的ID
 * @param {Boolean} conversation.deleted 是否逻辑删除
 * @param {Number} conversation.lastMessageTime 最后一条消息时间
 * @param {String} conversation.lastMessageContent 最后一条消息内容
 * @param {Number} conversation.unreadCount 未读消息数
 */
export const saveConversation = (conversation) => {
  if (!conversation || !conversation.id) return

  try {
    const conversations = getAllConversations()
    const index = conversations.findIndex(c => c.id === conversation.id)
    
    if (index >= 0) {
      // 更新现有会话
      conversations[index] = { ...conversations[index], ...conversation }
    } else {
      // 添加新会话
      conversations.push(conversation)
    }
    
    uni.setStorageSync(KEY_CONVERSATIONS, JSON.stringify(conversations))
  } catch (error) {
    console.error('保存会话失败:', error)
  }
}

/**
 * 获取会话信息
 * @param {String} conversationId 会话ID
 * @returns {Object|null} 会话信息
 */
export const getConversation = (conversationId) => {
  if (!conversationId) return null

  try {
    const conversations = getAllConversations()
    return conversations.find(c => c.id === conversationId) || null
  } catch (error) {
    console.error('获取会话失败:', error)
    return null
  }
}

/**
 * 获取未删除的会话列表
 * @returns {Array} 未删除的会话列表
 */
export const getActiveConversations = () => {
  try {
    const conversations = getAllConversations()
    return conversations.filter(c => !c.deleted)
  } catch (error) {
    console.error('获取活跃会话列表失败:', error)
    return []
  }
}

/**
 * 标记会话为已删除（逻辑删除）
 * @param {String} conversationId 会话ID
 */
export const markConversationDeleted = (conversationId) => {
  if (!conversationId) return

  try {
    const conversations = getAllConversations()
    const index = conversations.findIndex(c => c.id === conversationId)
    
    if (index >= 0) {
      conversations[index].deleted = true
      uni.setStorageSync(KEY_CONVERSATIONS, JSON.stringify(conversations))
    }
  } catch (error) {
    console.error('标记会话删除失败:', error)
  }
}

/**
 * 恢复会话（取消逻辑删除）
 * @param {String} conversationId 会话ID
 */
export const restoreConversation = (conversationId) => {
  if (!conversationId) return

  try {
    const conversations = getAllConversations()
    const index = conversations.findIndex(c => c.id === conversationId)
    
    if (index >= 0) {
      conversations[index].deleted = false
      uni.setStorageSync(KEY_CONVERSATIONS, JSON.stringify(conversations))
    }
  } catch (error) {
    console.error('恢复会话失败:', error)
  }
}

/**
 * 更新会话的最后消息信息
 * @param {String} conversationId 会话ID
 * @param {String} content 消息内容
 * @param {Number} time 消息时间
 */
export const updateConversationLastMessage = (conversationId, content, time) => {
  if (!conversationId) return

  try {
    const conversations = getAllConversations()
    const index = conversations.findIndex(c => c.id === conversationId)
    
    if (index >= 0) {
      conversations[index].lastMessageContent = content
      conversations[index].lastMessageTime = time
      conversations[index].deleted = false // 有新消息时自动恢复
      uni.setStorageSync(KEY_CONVERSATIONS, JSON.stringify(conversations))
    }
  } catch (error) {
    console.error('更新会话最后消息失败:', error)
  }
}

/**
 * 增加会话未读数
 * @param {String} conversationId 会话ID
 * @param {Number} count 增加的数量，默认为1
 */
export const incrementUnreadCount = (conversationId, count = 1) => {
  if (!conversationId) return

  try {
    const conversations = getAllConversations()
    const index = conversations.findIndex(c => c.id === conversationId)
    
    if (index >= 0) {
      conversations[index].unreadCount = (conversations[index].unreadCount || 0) + count
      conversations[index].deleted = false // 有新消息时自动恢复
      uni.setStorageSync(KEY_CONVERSATIONS, JSON.stringify(conversations))
    }
  } catch (error) {
    console.error('增加未读数失败:', error)
  }
}

/**
 * 清除会话未读数
 * @param {String} conversationId 会话ID
 */
export const clearUnreadCount = (conversationId) => {
  if (!conversationId) return

  try {
    const conversations = getAllConversations()
    const index = conversations.findIndex(c => c.id === conversationId)
    
    if (index >= 0) {
      conversations[index].unreadCount = 0
      uni.setStorageSync(KEY_CONVERSATIONS, JSON.stringify(conversations))
    }
  } catch (error) {
    console.error('清除未读数失败:', error)
  }
}

/**
 * 生成会话ID（确保顺序一致）
 * @param {String|Number} userId1 用户1的ID
 * @param {String|Number} userId2 用户2的ID
 * @returns {String} 会话ID
 */
export const generateConversationId = (userId1, userId2) => {
  if (!userId1 || !userId2) return null
  // 确保ID顺序一致，小的在前
  const ids = [String(userId1), String(userId2)].sort()
  return `${ids[0]}_${ids[1]}`
}

