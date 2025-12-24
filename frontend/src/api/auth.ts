import request from './request'

export interface LoginResponse {
  accessToken: string
  refreshToken: string
  tokenType: string
  expiresIn: number
  user: any
}

export function login(username: string, password: string, loginType: 'USER' | 'ADMIN' = 'USER') {
  return request.post<LoginResponse>('/auth/login', { username, password, loginType })
}

export function register(username: string, password: string, nickname?: string) {
  return request.post('/auth/register', { username, password, nickname })
}

export function refreshToken(refreshToken: string) {
  return request.post('/auth/refresh', { refreshToken })
}

export function logout() {
  return request.post('/auth/logout')
}











