import request from './request'

export interface Message {
  id: number
  senderId: number
  receiverId: number
  content: string
  messageType: string
  status: string
  createTime: string
  deliveredTime?: string
  readTime?: string
  // 前端展示字段
  senderNickname?: string
  senderAvatar?: string
}

export interface SendMessageRequest {
  receiverId: number
  content: string
  messageType?: string
}

// 私信会话
export interface Conversation {
  id: number
  userId: number
  otherUserId: number
  lastMessageId?: number
  lastMessageContent?: string
  lastMessageTime: string
  unreadCount: number
}

/**
 * 发送消息（REST API）
 */
export function sendMessage(data: SendMessageRequest) {
  return request.post<Message>('/message/send', data)
}

/**
 * 发送私信（私信模块）
 */
export function sendPrivateMessage(data: SendMessageRequest) {
  return request.post<Message>('/message/private/send', data)
}

/**
 * 获取未接收的消息
 */
export function getUnreceivedMessages() {
  return request.get<Message[]>('/message/unreceived')
}

/**
 * 标记消息为已送达
 */
export function markMessagesAsDelivered(messageIds: number[]) {
  return request.post('/message/mark-delivered', { messageIds })
}

/**
 * 标记消息为已读
 */
export function markMessagesAsRead(messageIds: number[]) {
  return request.post('/message/mark-read', { messageIds })
}

/**
 * 获取会话消息历史
 */
export function getConversationMessages(otherUserId: number, limit: number = 50) {
  return request.get<Message[]>(`/message/private/history?otherUserId=${otherUserId}&limit=${limit}`)
}

/**
 * 获取私信会话列表
 */
export function getPrivateConversations(limit: number = 20) {
  return request.get<Conversation[]>(`/message/private/conversations?limit=${limit}`)
}

/**
 * 检查用户是否在线
 */
export function checkUserOnline(userId: number) {
  return request.get<boolean>(`/connection/online/${userId}`)
}

/**
 * 心跳
 */
export function heartbeat() {
  return request.post('/connection/heartbeat')
}



