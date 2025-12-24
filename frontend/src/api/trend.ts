import request from './request'

export interface Trend {
  id: number
  title: string
  tweetCount: number
}

// 如果后端尚未实现，前端可临时调用本函数返回 mock
export async function getTrends (): Promise<Trend[]> {
  try {
    const resp = await request.get<{ data: Trend[] }>('/trend/list')
    return (resp.data as any).data || resp.data
  } catch {
    // fallback mock
    return [
      { id: 1, title: '#Java 开发', tweetCount: 120000 },
      { id: 2, title: '#Vue3', tweetCount: 78000 },
      { id: 3, title: 'JustWord 项目', tweetCount: 64000 },
      { id: 4, title: 'Redis 性能', tweetCount: 52000 },
      { id: 5, title: '#AI 大模型', tweetCount: 50000 }
    ]
  }
}

