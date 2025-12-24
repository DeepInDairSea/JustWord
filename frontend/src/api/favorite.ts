import request from './request'

export interface Favorite {
  id: number
  userId: number
  contentId: number
  createTime: string
}

export interface FavoriteContentResponse {
  records: Array<{
    favorite: Favorite
    content: any
  }>
  total: number
  size: number
  current: number
  pages: number
}

/**
 * 添加收藏
 */
export function addFavorite(contentId: number) {
  return request.post('/favorite/add', { contentId })
}

/**
 * 取消收藏
 */
export function removeFavorite(contentId: number) {
  return request.post('/favorite/remove', { contentId })
}

/**
 * 检查是否已收藏
 */
export function checkFavorite(contentId: number) {
  return request.get<boolean>('/favorite/check', {
    params: { contentId }
  })
}

/**
 * 获取内容收藏数量
 */
export function getFavoriteCount(contentId: number) {
  return request.get<number>('/favorite/count', {
    params: { contentId }
  })
}

/**
 * 获取用户收藏的内容详情列表
 */
import type { ContentListResponse } from './content'
import type { ContentQueryParams } from './content'

export function getFavoriteContents(page: number = 1, size: number = 10, filters?: ContentQueryParams) {
  return request.get<ContentListResponse>('/favorite/contents', {
    params: { page, size, ...(filters || {}) }
  })
}

/**
 * 获取指定用户收藏的内容列表（直接调用content-service）
 */
export function getUserFavoriteContents(userId: number, page: number = 1, size: number = 10, filters?: ContentQueryParams) {
  return request.get<ContentListResponse>(`/favorite/user-contents/${userId}`, {
    params: { page, size, ...(filters || {}) }
  })
}

