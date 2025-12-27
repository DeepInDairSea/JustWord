// 全局评论缓存 Map
import { ref } from 'vue'

export const commentMap = ref(new Map()) // id -> Comment
export const clearCommentCache = () => commentMap.value.clear()

export const addCommentToCache = (comment) => {
  if (!comment || !comment.id) return
  commentMap.value.set(comment.id, comment)
  // 递归子评论
  if (comment.allReplies && comment.allReplies.length) {
    comment.allReplies.forEach(addCommentToCache)
  }
}

export const addCommentsBatch = (comments=[]) => {
  comments.forEach(addCommentToCache)
}

export const safeGetComment = (id) => commentMap.value.get(id) || null


