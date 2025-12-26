/**
 * API 请求封装
 * 统一导出所有 API 方法
 */

import request from '../utils/request'

// 认证相关
export const authApi = {
  login: (username, password, role = 'USER') => {
    return request.post('/auth/login', { username, password, role })
  },
  register: (username, password, nickname) => {
    return request.post('/auth/register', { username, password, nickname })
  },
  refreshToken: (refreshToken) => {
    return request.post('/auth/refresh', { refreshToken })
  },
  logout: () => {
    return request.post('/auth/logout')
  }
}

// 用户相关
export const userApi = {
  getUserInfo: () => {
    return request.get('/user/me')
  },
  getUserProfile: (userId) => {
    return request.get(`/user/profile/${userId}`)
  },
  batchGetUserProfiles: (userIds) => {
    return request.post('/user/batch-profiles', { ids: userIds })
  },
  followUser: (targetUserId) => {
    return request.post(`/user/${targetUserId}/follow`)
  },
  unfollowUser: (targetUserId) => {
    return request.delete(`/user/${targetUserId}/follow`)
  },
  updateProfile: (data) => {
    return request.put('/user/me', data)
  }
}

// 内容相关
export const contentApi = {
  getContentList: (page = 1, size = 10, params = {}) => {
    return request.get('/content/list', { page, size, ...params })
  },
  getContentDetail: (contentId) => {
    return request.get(`/content/detail/${contentId}`)
  },
  createContent: (data) => {
    // 兼容两种调用方式：直接传 text 字符串，或传对象 { text, images, contentType }
    if (typeof data === 'string') {
      return request.post('/content/create', { text: data })
    }
    return request.post('/content/create', data)
  },
  updateContent: (contentId, text) => {
    return request.put(`/content/${contentId}`, { text })
  },
  deleteContent: (contentId) => {
    return request.delete(`/content/${contentId}`)
  },
  searchContent: (keyword, page = 1, size = 10) => {
    return request.get('/content/search', { keyword, page, size })
  },
  getUserContents: (userId, page = 1, size = 10) => {
    return request.get(`/content/user-contents/${userId}`, { page, size })
  },
  batchCheckStatus: (contentIds) => {
    // 使用批量状态接口
    return request.post('/content/status/batch', { contentIds }).then(res => {
      return { data: res.data?.data || res.data }
    })
  }
}

// 点赞相关
export const likeApi = {
  likeContent: (contentId) => {
    return request.post('/like/add', { contentId })
  },
  unlikeContent: (contentId) => {
    return request.post('/like/remove', { contentId })
  },
  checkLike: (contentId) => {
    return request.get('/like/check', { contentId })
  },
  getLikeCount: (contentId) => {
    return request.get('/like/count', { contentId })
  },
  batchCheckLiked: (contentIds) => {
    // 使用批量状态接口
    return request.post('/content/status/batch', { contentIds }).then(res => {
      return { data: res.data?.data?.likeStatus || {} }
    })
  },
  getLikeContents: (page = 1, size = 10) => {
    return request.get('/like/contents', { page, size })
  },
  getUserLikeContents: (userId, page = 1, size = 10) => {
    return request.get(`/like/user-contents/${userId}`, { page, size })
  }
}

// 收藏相关
export const favoriteApi = {
  favoriteContent: (contentId) => {
    return request.post('/favorite/add', { contentId })
  },
  unfavoriteContent: (contentId) => {
    return request.post('/favorite/remove', { contentId })
  },
  checkFavorite: (contentId) => {
    return request.get('/favorite/check', { contentId })
  },
  getFavoriteCount: (contentId) => {
    return request.get('/favorite/count', { contentId })
  },
  batchCheckFavorited: (contentIds) => {
    // 使用批量状态接口
    return request.post('/content/status/batch', { contentIds }).then(res => {
      return { data: res.data?.data?.favoriteStatus || {} }
    })
  },
  getFavoriteContents: (page = 1, size = 10) => {
    return request.get('/favorite/contents', { page, size })
  },
  getUserFavoriteContents: (userId, page = 1, size = 10) => {
    return request.get(`/favorite/user-contents/${userId}`, { page, size })
  }
}

// 评论相关
export const commentApi = {
  addComment: (contentId, text, parentId = null) => {
    return request.post('/comment/add', { contentId, text, parentId })
  },
  deleteComment: (commentId) => {
    return request.delete(`/comment/${commentId}`)
  },
  getComments: (contentId, page = 1, size = 10) => {
    return request.get('/comment/list', { contentId, page, size })
  },
  getLatestComments: (contentId, limit = 2) => {
    return request.get('/comment/latest', { contentId, limit })
  },
  getReplies: (parentId, page = 1, size = 10) => {
    return request.get('/comment/replies', { parentId, page, size })
  },
  likeComment: (commentId) => {
    return request.post(`/comment/${commentId}/like`)
  },
  unlikeComment: (commentId) => {
    return request.post(`/comment/${commentId}/unlike`)
  },
  batchCheckLiked: (commentIds) => {
    return request.post('/comment/batch-check-liked', { commentIds })
  },
  getCommentCount: (contentId) => {
    return request.get('/comment/count', { contentId })
  },
  batchGetCommentCount: (contentIds) => {
    return request.post('/comment/batch-count', { contentIds })
  }
}

// 消息相关
export const messageApi = {
  sendMessage: (data) => {
    return request.post('/message/send', data)
  },
  getUnreceivedMessages: () => {
    return request.get('/message/unreceived')
  },
  sendPrivateMessage: (receiverId, content) => {
    // 兼容两种调用方式：直接传对象或分别传参数
    if (typeof receiverId === 'object') {
      return request.post('/message/private/send', receiverId)
    }
    return request.post('/message/private/send', { receiverId, content })
  },
  getPrivateConversations: (limit = 20) => {
    return request.get('/message/private/conversations', { limit })
  },
  getConversationMessages: (otherUserId, limit = 50) => {
    return request.get('/message/private/history', { otherUserId, limit })
  }
}

// 趋势相关
export const trendApi = {
  getHotContents: (limit = 10) => {
    return request.get('/trend/hot-contents', { limit })
  },
  getActiveAuthors: (limit = 10) => {
    return request.get('/trend/active-authors', { limit })
  },
  // 获取今日热点内容（按最近一天访问量排序）
  getHotContentsToday: (limit = 50) => {
    return request.get('/content/hot/today', { limit })
  },
  // 获取今日热门作者（按最近一天访问量排序）
  getHotAuthorsToday: (limit = 10) => {
    return request.get('/content/hot/authors/today', { limit })
  }
}

// 评论相关
export const commentApi = {
  addComment: (contentId, text, parentId = null) => {
    // 确保参数名称与后端匹配
    return request.post('/comment/add', { 
      contentId: contentId, 
      text: text, 
      parentId: parentId 
    })
  },
  deleteComment: (commentId) => {
    return request.delete(`/comment/${commentId}`)
  },
  getComments: (contentId, page = 1, size = 10) => {
    // 确保参数名称与后端匹配
    return request.get('/comment/list', { 
      contentId: contentId, 
      page: page, 
      size: size 
    })
  },
  getLatestComments: (contentId, limit = 2) => {
    // 确保参数名称与后端匹配
    return request.get('/comment/latest', { 
      contentId: contentId, 
      limit: limit 
    })
  },
  getHotComments: (contentId, count = 2) => {
    // 获取热点评论（用于首页预览）
    return request.get('/comment/hot-comments', { 
      contentId: contentId, 
      count: count 
    })
  },
  getReplies: (commentId, size = 2) => {
    // 获取评论的回复列表（前N条，用于详情页）
    return request.get(`/comment/${commentId}/replies`, { 
      size: size 
    })
  },
  getRepliesPage: (parentId, page = 1, size = 10) => {
    // 获取评论的回复列表（分页）
    return request.get('/comment/replies', { 
      parentId: parentId, 
      page: page, 
      size: size 
    })
  },
  likeComment: (commentId) => {
    return request.post(`/comment/${commentId}/like`)
  },
  unlikeComment: (commentId) => {
    return request.post(`/comment/${commentId}/unlike`)
  },
  batchCheckLiked: (commentIds) => {
    // 确保参数名称与后端匹配
    return request.post('/comment/batch-check-liked', { 
      commentIds: commentIds 
    })
  },
  getCommentCount: (contentId) => {
    // 确保参数名称与后端匹配
    return request.get('/comment/count', { 
      contentId: contentId 
    })
  },
  batchGetCommentCount: (contentIds) => {
    // 确保参数名称与后端匹配
    return request.post('/comment/batch-count', { 
      contentIds: contentIds 
    })
  }
}

export default {
  auth: authApi,
  user: userApi,
  content: contentApi,
  like: likeApi,
  favorite: favoriteApi,
  message: messageApi,
  trend: trendApi,
  comment: commentApi
}


