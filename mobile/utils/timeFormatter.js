/**
 * 时间格式化工具
 * 按照抖音风格格式化时间显示
 */

/**
 * 格式化会话时间
 * @param {String|Date} time 时间
 * @returns {String} 格式化后的时间字符串
 */
export const formatConversationTime = (time) => {
  if (!time) return ''
  
  const date = new Date(time)
  const now = new Date()
  
  // 检查日期是否是今天
  const isToday = date.toDateString() === now.toDateString()
  // 检查日期是否是昨天
  const yesterday = new Date(now)
  yesterday.setDate(yesterday.getDate() - 1)
  const isYesterday = date.toDateString() === yesterday.toDateString()
  
  if (isToday) {
    // 今天：显示时间，如 "14:30"
    const hours = date.getHours().toString().padStart(2, '0')
    const minutes = date.getMinutes().toString().padStart(2, '0')
    return `${hours}:${minutes}`
  } else if (isYesterday) {
    // 昨天：显示 "昨天"
    return '昨天'
  } else {
    // 更早：显示日期，如 "12/25"
    const month = (date.getMonth() + 1).toString().padStart(2, '0')
    const day = date.getDate().toString().padStart(2, '0')
    return `${month}/${day}`
  }
}

/**
 * 格式化消息时间（聊天窗口内）
 * @param {String|Date} time 时间
 * @returns {String} 格式化后的时间字符串
 */
export const formatMessageTime = (time) => {
  if (!time) return ''
  
  const date = new Date(time)
  const now = new Date()
  
  // 检查日期是否是今天
  const isToday = date.toDateString() === now.toDateString()
  
  if (isToday) {
    // 今天：显示时间，如 "14:30"
    const hours = date.getHours().toString().padStart(2, '0')
    const minutes = date.getMinutes().toString().padStart(2, '0')
    return `${hours}:${minutes}`
  } else {
    // 更早：显示日期和时间，如 "12/25 14:30"
    const month = (date.getMonth() + 1).toString().padStart(2, '0')
    const day = date.getDate().toString().padStart(2, '0')
    const hours = date.getHours().toString().padStart(2, '0')
    const minutes = date.getMinutes().toString().padStart(2, '0')
    return `${month}/${day} ${hours}:${minutes}`
  }
}

/**
 * 格式化相对时间
 * @param {String|Date} time 时间
 * @returns {String} 格式化后的时间字符串
 */
export const formatRelativeTime = (time) => {
  if (!time) return ''
  
  const date = new Date(time)
  const now = new Date()
  const diff = now - date
  
  const minutes = Math.floor(diff / 60000)
  const hours = Math.floor(diff / 3600000)
  const days = Math.floor(diff / 86400000)
  
  if (minutes < 1) return '刚刚'
  if (minutes < 60) return `${minutes}分钟前`
  if (hours < 24) return `${hours}小时前`
  if (days < 7) return `${days}天前`
  
  return formatConversationTime(time)
}








