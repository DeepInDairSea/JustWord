/**
 * WebSocket 服务
 * 用于接收实时消息推送
 */

let ws = null
let reconnectTimer = null
let heartbeatTimer = null
let reconnectCount = 0
const MAX_RECONNECT_COUNT = 5
const RECONNECT_DELAY = 3000 // 3秒
const HEARTBEAT_INTERVAL = 30000 // 30秒

// 事件监听器
const listeners = {
  open: [],
  close: [],
  error: [],
  message: []
}

/**
 * 获取 WebSocket URL
 */
const getWebSocketURL = () => {
  // 从 request.js 获取相同的 base URL
  // 注意：这里需要与 request.js 中的 BASE_URL 保持一致
  const baseURL = 'http://192.168.0.105:7070'
  // WebSocket URL（根据后端实际配置调整）
  // 如果后端 WebSocket 路径不同，请修改这里的路径
  const wsProtocol = baseURL.startsWith('https') ? 'wss' : 'ws'
  const wsHost = baseURL.replace(/^https?:\/\//, '')
  // 根据后端实际 WebSocket 端点调整路径
  return `${wsProtocol}://${wsHost}/ws/message`
}

/**
 * 获取认证 token
 */
const getToken = () => {
  try {
    return uni.getStorageSync('justword:token') || ''
  } catch (error) {
    return ''
  }
}

/**
 * 连接 WebSocket
 */
export const connect = () => {
  if (ws && ws.readyState === WebSocket.OPEN) {
    console.log('WebSocket 已连接，无需重复连接')
    return
  }

  const token = getToken()
  if (!token) {
    console.warn('未找到 token，无法连接 WebSocket')
    return
  }

  try {
    const url = getWebSocketURL()
    console.log('正在连接 WebSocket:', url)
    
    // uni-app 的 WebSocket API
    ws = uni.connectSocket({
      url: url,
      header: {
        'Authorization': `Bearer ${token}`
      },
      success: () => {
        console.log('WebSocket 连接请求已发送')
      },
      fail: (error) => {
        console.error('WebSocket 连接失败:', error)
        emit('error', error)
        scheduleReconnect()
      }
    })

    // 监听连接打开
    ws.onOpen(() => {
      console.log('WebSocket 连接已打开')
      reconnectCount = 0
      emit('open')
      startHeartbeat()
    })

    // 监听消息
    ws.onMessage((res) => {
      try {
        const data = typeof res.data === 'string' ? JSON.parse(res.data) : res.data
        console.log('收到 WebSocket 消息:', data)
        emit('message', data)
      } catch (error) {
        console.error('解析 WebSocket 消息失败:', error)
      }
    })

    // 监听错误
    ws.onError((error) => {
      console.error('WebSocket 错误:', error)
      emit('error', error)
    })

    // 监听连接关闭
    ws.onClose(() => {
      console.log('WebSocket 连接已关闭')
      stopHeartbeat()
      emit('close')
      
      // 如果不是主动关闭，则尝试重连
      if (reconnectCount < MAX_RECONNECT_COUNT) {
        scheduleReconnect()
      } else {
        console.error('WebSocket 重连次数已达上限')
      }
    })
  } catch (error) {
    console.error('创建 WebSocket 连接失败:', error)
    emit('error', error)
    scheduleReconnect()
  }
}

/**
 * 断开 WebSocket 连接
 */
export const disconnect = () => {
  if (reconnectTimer) {
    clearTimeout(reconnectTimer)
    reconnectTimer = null
  }
  
  stopHeartbeat()
  
  if (ws) {
    ws.close()
    ws = null
  }
  
  reconnectCount = 0
  console.log('WebSocket 已断开')
}

/**
 * 发送消息
 */
export const send = (data) => {
  if (!ws || ws.readyState !== WebSocket.OPEN) {
    console.warn('WebSocket 未连接，无法发送消息')
    return false
  }

  try {
    const message = typeof data === 'string' ? data : JSON.stringify(data)
    ws.send({
      data: message,
      success: () => {
        console.log('WebSocket 消息已发送:', data)
      },
      fail: (error) => {
        console.error('WebSocket 发送消息失败:', error)
      }
    })
    return true
  } catch (error) {
    console.error('发送 WebSocket 消息异常:', error)
    return false
  }
}

/**
 * 发送心跳
 */
const startHeartbeat = () => {
  stopHeartbeat()
  
  heartbeatTimer = setInterval(() => {
    if (ws && ws.readyState === WebSocket.OPEN) {
      send({
        type: 'ping',
        timestamp: Date.now()
      })
    }
  }, HEARTBEAT_INTERVAL)
}

/**
 * 停止心跳
 */
const stopHeartbeat = () => {
  if (heartbeatTimer) {
    clearInterval(heartbeatTimer)
    heartbeatTimer = null
  }
}

/**
 * 安排重连
 */
const scheduleReconnect = () => {
  if (reconnectTimer) {
    return
  }

  reconnectCount++
  const delay = RECONNECT_DELAY * reconnectCount
  
  console.log(`将在 ${delay}ms 后尝试重连 WebSocket (第 ${reconnectCount} 次)`)
  
  reconnectTimer = setTimeout(() => {
    reconnectTimer = null
    connect()
  }, delay)
}

/**
 * 添加事件监听器
 */
export const on = (event, callback) => {
  if (listeners[event]) {
    listeners[event].push(callback)
  }
}

/**
 * 移除事件监听器
 */
export const off = (event, callback) => {
  if (listeners[event]) {
    const index = listeners[event].indexOf(callback)
    if (index >= 0) {
      listeners[event].splice(index, 1)
    }
  }
}

/**
 * 触发事件
 */
const emit = (event, data) => {
  if (listeners[event]) {
    listeners[event].forEach(callback => {
      try {
        callback(data)
      } catch (error) {
        console.error(`执行 ${event} 事件监听器失败:`, error)
      }
    })
  }
}

/**
 * 获取连接状态
 */
export const getState = () => {
  if (!ws) return WebSocket.CLOSED
  return ws.readyState || WebSocket.CLOSED
}

/**
 * 检查是否已连接
 */
export const isConnected = () => {
  return ws && ws.readyState === WebSocket.OPEN
}

export default {
  connect,
  disconnect,
  send,
  on,
  off,
  getState,
  isConnected
}

