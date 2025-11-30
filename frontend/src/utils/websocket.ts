import { ElMessage } from 'element-plus'
import type { Message } from '@/api/message'

export interface WebSocketMessage {
  type: 'message' | 'user_online' | 'error'
  data: any
}

export class WebSocketClient {
  private ws: WebSocket | null = null
  private url: string
  private userId: number | null = null
  private reconnectAttempts = 0
  private maxReconnectAttempts = 5
  private reconnectDelay = 3000
  private heartbeatInterval: number | null = null
  private messageHandlers: Map<string, (data: any) => void> = new Map()
  private isManualClose = false

  constructor(url: string) {
    this.url = url
  }

  /**
   * 连接 WebSocket
   */
  connect(userId: number, token: string): Promise<void> {
    return new Promise((resolve, reject) => {
      if (this.ws?.readyState === WebSocket.OPEN) {
        resolve()
        return
      }

      this.userId = userId
      this.isManualClose = false

      try {
        // 使用 SockJS 或原生 WebSocket
        const wsUrl = `${this.url}?user-id=${userId}`
        this.ws = new WebSocket(wsUrl)

        this.ws.onopen = () => {
          console.log('WebSocket 连接成功')
          this.reconnectAttempts = 0
          this.startHeartbeat()
          this.notifyUserOnline()
          resolve()
        }

        this.ws.onmessage = (event) => {
          try {
            const message: WebSocketMessage = JSON.parse(event.data)
            this.handleMessage(message)
          } catch (error) {
            console.error('解析 WebSocket 消息失败:', error)
          }
        }

        this.ws.onerror = (error) => {
          console.error('WebSocket 错误:', error)
          reject(error)
        }

        this.ws.onclose = () => {
          console.log('WebSocket 连接关闭')
          this.stopHeartbeat()
          
          if (!this.isManualClose && this.reconnectAttempts < this.maxReconnectAttempts) {
            this.reconnect()
          }
        }
      } catch (error) {
        reject(error)
      }
    })
  }

  /**
   * 断开连接
   */
  disconnect() {
    this.isManualClose = true
    this.stopHeartbeat()
    if (this.ws) {
      this.ws.close()
      this.ws = null
    }
  }

  /**
   * 发送消息
   */
  sendMessage(receiverId: number, content: string, messageType: string = 'text') {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
      ElMessage.warning('连接未建立，请稍后再试')
      return false
    }

    try {
      const message = {
        receiverId,
        content,
        messageType
      }
      this.ws.send(JSON.stringify(message))
      return true
    } catch (error) {
      console.error('发送消息失败:', error)
      ElMessage.error('发送消息失败')
      return false
    }
  }

  /**
   * 通知用户上线
   */
  private notifyUserOnline() {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) {
      return
    }

    try {
      const message = {
        connectionId: this.ws.url // 使用连接 URL 作为连接ID
      }
      this.ws.send(JSON.stringify(message))
    } catch (error) {
      console.error('通知用户上线失败:', error)
    }
  }

  /**
   * 处理接收到的消息
   */
  private handleMessage(message: WebSocketMessage) {
    switch (message.type) {
      case 'message':
        // 触发消息处理器
        const messageHandler = this.messageHandlers.get('message')
        if (messageHandler) {
          messageHandler(message.data)
        }
        break
      case 'user_online':
        const onlineHandler = this.messageHandlers.get('user_online')
        if (onlineHandler) {
          onlineHandler(message.data)
        }
        break
      case 'error':
        ElMessage.error(message.data?.message || '发生错误')
        break
    }
  }

  /**
   * 注册消息处理器
   */
  on(event: string, handler: (data: any) => void) {
    this.messageHandlers.set(event, handler)
  }

  /**
   * 移除消息处理器
   */
  off(event: string) {
    this.messageHandlers.delete(event)
  }

  /**
   * 重连
   */
  private reconnect() {
    this.reconnectAttempts++
    console.log(`尝试重连 (${this.reconnectAttempts}/${this.maxReconnectAttempts})...`)
    
    setTimeout(() => {
      if (this.userId) {
        const token = localStorage.getItem('accessToken') || ''
        this.connect(this.userId, token).catch((error) => {
          console.error('重连失败:', error)
        })
      }
    }, this.reconnectDelay)
  }

  /**
   * 开始心跳
   */
  private startHeartbeat() {
    this.stopHeartbeat()
    this.heartbeatInterval = window.setInterval(() => {
      if (this.ws?.readyState === WebSocket.OPEN) {
        // 发送心跳消息（ping）
        this.ws.send(JSON.stringify({ type: 'ping' }))
      }
    }, 30000) // 30秒心跳
  }

  /**
   * 停止心跳
   */
  private stopHeartbeat() {
    if (this.heartbeatInterval) {
      clearInterval(this.heartbeatInterval)
      this.heartbeatInterval = null
    }
  }

  /**
   * 检查连接状态
   */
  isConnected(): boolean {
    return this.ws?.readyState === WebSocket.OPEN
  }
}

// 单例模式
let wsClient: WebSocketClient | null = null

export function getWebSocketClient(): WebSocketClient {
  if (!wsClient) {
    // 根据环境配置 WebSocket URL
    // 注意：如果使用 Gateway，需要确保 Gateway 支持 WebSocket 转发
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const host = window.location.host
    // 使用 /ws/message 路径，Gateway 会转发到消息服务
    const wsUrl = `${protocol}//${host}/ws/message`
    wsClient = new WebSocketClient(wsUrl)
  }
  return wsClient
}

