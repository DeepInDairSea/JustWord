import request from './request'

/**
 * 添加点赞
 */
export function addLike(contentId: number) {
  return request.post('/like/add', { contentId })
}

/**
 * 取消点赞
 */
export function removeLike(contentId: number) {
  return request.post('/like/remove', { contentId })
}

/**
 * 检查是否已点赞
 */
export function checkLike(contentId: number) {
  return request.get<boolean>('/like/check', {
    params: { contentId }
  })
}

/**
 * 获取内容点赞数量
 */
export function getLikeCount(contentId: number) {
  return request.get<number>('/like/count', {
    params: { contentId }
  })
}

/**
 * 获取用户点赞的内容详情列表
 */
import type { ContentListResponse } from './content'
import type { ContentQueryParams } from './content'

export function getLikeContents(page: number = 1, size: number = 10, filters?: ContentQueryParams) {
  return request.get<ContentListResponse>('/like/contents', {
    params: { page, size, ...(filters || {}) }
  })
}

/**
 * 获取指定用户点赞的内容列表（直接调用content-service）
 */
export function getUserLikeContents(userId: number, page: number = 1, size: number = 10, filters?: ContentQueryParams) {
  return request.get<ContentListResponse>(`/like/user-contents/${userId}`, {
    params: { page, size, ...(filters || {}) }
  })
}

