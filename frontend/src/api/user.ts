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

