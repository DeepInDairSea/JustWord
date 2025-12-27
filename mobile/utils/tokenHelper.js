/**
 * Token工具类
 * 用于解析和检查JWT token
 */

/**
 * 解析JWT token，获取payload
 */
export const parseToken = (token) => {
  if (!token) return null
  
  try {
    const parts = token.split('.')
    if (parts.length !== 3) return null
    
    const payload = parts[1]
    const decoded = decodeURIComponent(
      atob(payload)
        .split('')
        .map(c => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
        .join('')
    )
    
    return JSON.parse(decoded)
  } catch (error) {
    console.error('解析token失败:', error)
    return null
  }
}

/**
 * 检查token是否过期
 * @param {string} token JWT token
 * @returns {boolean} true表示过期，false表示未过期
 */
export const isTokenExpired = (token) => {
  if (!token) return true
  
  const payload = parseToken(token)
  if (!payload || !payload.exp) return true
  
  const exp = payload.exp * 1000 // JWT的exp是秒，转换为毫秒
  const now = Date.now()
  
  return now >= exp
}

/**
 * 获取token剩余时间（毫秒）
 * @param {string} token JWT token
 * @returns {number} 剩余时间（毫秒），如果已过期或无效返回0
 */
export const getTokenRemainingTime = (token) => {
  if (!token) return 0
  
  const payload = parseToken(token)
  if (!payload || !payload.exp) return 0
  
  const exp = payload.exp * 1000 // JWT的exp是秒，转换为毫秒
  const now = Date.now()
  const remaining = exp - now
  
  return remaining > 0 ? remaining : 0
}

/**
 * 检查token是否需要续期（剩余时间小于7天）
 * @param {string} token JWT token
 * @returns {boolean} true表示需要续期
 */
export const shouldRefreshToken = (token) => {
  const remainingTime = getTokenRemainingTime(token)
  const sevenDays = 7 * 24 * 60 * 60 * 1000 // 7天的毫秒数
  
  return remainingTime > 0 && remainingTime < sevenDays
}

/**
 * 获取token剩余天数
 * @param {string} token JWT token
 * @returns {number} 剩余天数，如果已过期返回0
 */
export const getTokenRemainingDays = (token) => {
  const remainingTime = getTokenRemainingTime(token)
  const oneDay = 24 * 60 * 60 * 1000
  
  return Math.floor(remainingTime / oneDay)
}








