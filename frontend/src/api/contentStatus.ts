import request from './request'

export interface ContentStatusResponse {
  favoriteStatus: Record<number, boolean>
  likeStatus: Record<number, boolean>
  favoriteCounts: Record<number, number>
  likeCounts: Record<number, number>
}

export function batchGetContentStatus(contentIds: number[]) {
  return request.post<ContentStatusResponse>('/content/status/batch', { contentIds })
}

