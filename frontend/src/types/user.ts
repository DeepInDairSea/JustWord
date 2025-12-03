export interface User {
  id: number
  username: string
  nickname: string
  avatar: string
  email?: string
  bio?: string
  createTime: string
  updateTime: string
  // 是否已关注（仅在用户主页等接口返回）
  isFollowing?: boolean
}



