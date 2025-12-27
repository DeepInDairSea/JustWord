export interface Content {
  id: number
  userId: number
  username: string
  nickname: string
  avatar: string
  text: string
  likeCount: number
  viewCount: number
  createTime: string
  updateTime: string
  highlightedText?: string // 高亮文本（搜索时使用）
}




















