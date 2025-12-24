import request from './request'
import type { Content } from '@/types/content'

export interface ContentListResponse {
  records: Content[]
  total: number
  size: number
  current: number
  pages: number
}

export function getContentList(page: number = 1, size: number = 10, filters?: ContentQueryParams) {
  return request.get<ContentListResponse>('/content/list', {
    params: { page, size, ...(filters || {}) }
  })
}

export function getContentById(id: number) {
  return request.get<Content>(`/content/detail/${id}`)
}

export function createContent(text: string) {
  return request.post<Content>('/content/create', { text })
}

export function updateContent(id: number, text: string) {
  return request.put<Content>(`/content/${id}`, { text })
}

export function deleteContent(id: number) {
  return request.delete(`/content/${id}`)
}

export interface ContentQueryParams {
  keyword?: string
  type?: string
  startDate?: string
  endDate?: string
  sortBy?: string
  sortOrder?: 'ASC' | 'DESC'
}

export function getUserContentList(
  userId: number,
  page: number = 1,
  size: number = 10,
  filters?: ContentQueryParams
) {
  // 直接调用content-service，保持服务解耦
  return request.get<ContentListResponse>(`/content/user-contents/${userId}`, {
    params: { page, size, ...(filters || {}) }
  })
}











