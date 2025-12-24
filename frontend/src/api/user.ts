import request from './request'
import type { User } from '@/types/user'

export function getUserInfo() {
  return request.get<User>('/user/me')
}

export function getUserById(id: number) {
  return request.get<User>(`/user/profile/${id}`)
}

export function updateUser(user: Partial<User>) {
  return request.put<User>('/user/me', user)
}

export function followUser(userId: number) {
  return request.post(`/user/${userId}/follow`)
}

export function unfollowUser(userId: number) {
  return request.delete(`/user/${userId}/follow`)
}

export function batchGetUserProfiles(ids: number[]) {
  return request.post<User[]>('/user/batch-profiles', { ids })
}

export interface UserStatistics {
  userId: number
  contentCount: number
  likeCount: number
  favoriteCount: number
  viewCount: number
  followerCount: number
  followingCount: number
  commentCount: number
  myFavoriteCount: number
  myLikeCount: number
}

export function getUserStatistics(userId: number) {
  return request.get<UserStatistics>(`/user/${userId}/statistics`)
}

export function refreshUserStatistics(userId: number) {
  return request.post<UserStatistics>(`/user/${userId}/statistics/refresh`)
}

export function searchUsers(keyword?: string, limit?: number) {
  const trimmed = keyword?.trim()
  const params: Record<string, any> = {}
  if (trimmed) {
    params.keyword = trimmed
  }
  if (limit && limit > 0) {
    params.limit = limit
  }
  return request.get<User[]>('/user/search', { params })
}



