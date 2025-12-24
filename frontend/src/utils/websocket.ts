import { Client, IMessage } from '@stomp/stompjs'
// 使用浏览器构建版本，避免在 Vite 中出现 global 未定义问题
import SockJS from 'sockjs-client/dist/sockjs.js'
import { ElMessage } from 'element-plus'

// WebSocket/STOMP 客户端封装（方案 A：遵循后端 STOMP + SockJS 规则）
export class WebSocketClient {
  private client: Client | null = null
  private userId: number | null = null
  private reconnectAttempts = 0
  private readonly maxReconnectAttempts = 5
  private readonly reconnectDelay = 3000
  private readonly url: string
  private readonly messageHandlers: Map<string, (data: any) => void> = new Map()

  constructor(url: string) {
    this.url = url
  }

  /**
   * 连接 STOMP WebSocket
   * - 后端端点：/ws/message （SockJS）
   * - 用户标识：通过 CONNECT 帧头中的 user-id 传递，后端在 WebSocketSecurityConfig 中读取
   */
  connect(userId: number, token: string): Promise<void> {
    this.userId = userId

    return new Promise((resolve, reject) => {
      if (this.client && this.client.connected) {
        resolve()
        return
      }

      const headers: Record<string, string> = {
        'user-id': String(userId)
      }
      if (token) {
        headers.Authorization = `Bearer ${token}`
      }

      // 创建 STOMP 客户端，使用 SockJS 连接后端 /ws/message 端点
      const client = new Client({
        // 使用 SockJS 工厂，而不是直接使用 brokerURL（便于兼容跨域和负载均衡）
        webSocketFactory: () => {
          // 直接连消息服务端口（8085），避免依赖 Gateway 对 /ws 的代理
          const host = window.location.hostname
          const sockUrl = `http://${host}:8085/ws/message`
          return new SockJS(sockUrl)
        },
        connectHeaders: headers,
        // 心跳配置（与后端互通）
        heartbeatIncoming: 30000,
        heartbeatOutgoing: 30000,
        reconnectDelay: this.reconnectDelay
      })

      client.onConnect = (frame) => {
        console.log('STOMP 已连接', frame.headers)
        this.client = client
        this.reconnectAttempts = 0

        // 订阅用户队列：/user/{userId}/queue/messages（私信）
        // const userDestination = `/user/${userId}/queue/messages`
        //正确写法：订阅 Spring 用户目的地时只写 /user/queue/...，服务会根据当前会话自动路由到该用户的 session。
        const userDestination = `/user/queue/messages`
        const userSubscription = client.subscribe(userDestination, (message: IMessage) => {
          console.log('收到私信消息帧')
          this.handleMessageFrame(message)
        })
        console.log('已订阅私信队列:', userSubscription)

        // 订阅大厅广播：/topic/hall
        const hallSubscription = client.subscribe('/topic/hall', (message: IMessage) => {
          console.log('收到大厅广播消息帧')
          this.handleMessageFrame(message)
        })
        console.log('已订阅大厅广播:', hallSubscription)

        // 通知后端：用户上线（对应 @MessageMapping(\"/user/online\")）
        try {
          client.publish({
            destination: '/app/user/online',
            body: JSON.stringify({
              // 使用 sessionId 或 URL 作为连接 ID，这里简单使用 STOMP session header
              connectionId: frame.headers['session'] || `session-${Date.now()}`
            })
          })
        } catch (error) {
          console.error('通知用户上线失败:', error)
        }

        resolve()
      }

      client.onStompError = (frame) => {
        console.error('STOMP 错误', frame.headers['message'], frame.body)
        ElMessage.error('消息服务连接错误')
      }

      client.onWebSocketError = (event) => {
        console.error('WebSocket 错误', event)
        if (!client.connected) {
          reject(event instanceof Error ? event : new Error('WebSocket 连接失败'))
        }
      }

      client.onWebSocketClose = () => {
        console.log('WebSocket 已关闭')
        this.client = null
        if (this.reconnectAttempts < this.maxReconnectAttempts) {
          this.reconnectAttempts++
          setTimeout(() => {
            if (this.userId) {
              const newToken = localStorage.getItem('accessToken') || ''
              this.connect(this.userId, newToken).catch((error) => {
                console.error('重连消息服务失败:', error)
              })
            }
          }, this.reconnectDelay)
        }
      }

      client.activate()
    })
  }

  /**
   * 断开连接
   */
  disconnect() {
    if (this.client) {
      this.client.deactivate()
      this.client = null
    }
  }

  /**
   * 发送消息
   * 对应后端 @MessageMapping(\"/message/send\")
   */
  sendMessage(receiverId: number, content: string, messageType: string = 'text') {
    if (!this.client || !this.client.connected) {
      ElMessage.warning('消息服务未连接，请稍后再试')
      return false
    }

    try {
      const payload = {
        receiverId,
        content,
        messageType
      }
      this.client.publish({
        destination: '/app/message/send',
        body: JSON.stringify(payload)
      })
      return true
    } catch (error) {
      console.error('发送消息失败:', error)
      ElMessage.error('发送消息失败')
      return false
    }
  }

  /**
   * 处理从 /user/{userId}/queue/messages 收到的消息
   * 后端发送的是 Message 或 Message 列表，这里统一透传给前端回调
   */
  private handleMessageFrame(frame: IMessage) {
    try {
      console.log('收到 STOMP 帧:', frame.body)
      const body = frame.body ? JSON.parse(frame.body) : null
      const handler = this.messageHandlers.get('message')
      if (handler) {
        console.log('调用消息处理器，消息内容:', body)
        handler(body)
      } else {
        console.warn('消息处理器未注册！')
      }
    } catch (error) {
      console.error('解析 STOMP 消息失败:', error, frame.body)
    }
  }

  /**
   * 注册消息处理器
   * event: \"message\" | 自定义事件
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
   * 检查连接状态
   */
  isConnected(): boolean {
    return !!this.client && this.client.connected
  }
}

// 单例模式
let wsClient: WebSocketClient | null = null

export function getWebSocketClient(): WebSocketClient {
  if (!wsClient) {
    // 这里的 URL 仅用于标识后端 SockJS 端点的基础路径
    // 实际连接时会在 connect() 中构造完整地址
    const host = window.location.hostname
    const url = `http://${host}:8085/ws/message`
    wsClient = new WebSocketClient(url)
  }
  return wsClient
}

