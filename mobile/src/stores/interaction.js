// 互动数据本地持久化存储
// 提供 setInteraction / getInteraction 方法供业务方使用
// 数据结构：Map<contentId, {
//   likeCount: number,
//   favoriteCount: number,
//   commentCount: number,
//   hasLiked: boolean,
//   hasFavorited: boolean,
// }>
//
// 注意：
// 1. 这里采用 uni-app 的本地存储能力（同浏览器 localStorage）。
// 2. 通过对象序列化后保存，App 冷启动/刷新后自动恢复。
// 3. 为避免 watch Map 性能开销，使用显式 saveToStorage() 调用，而不是深度侦听。

import { ref } from 'vue'

const STORAGE_KEY = '__INTERACTION_CACHE__'

// 将对象形式反序列化为 Map
const objectToMap = (obj = {}) => new Map(Object.entries(obj).map(([k, v]) => [Number(k), v]))
// 将 Map 序列化为普通对象，方便持久化
const mapToObject = (map) => {
  const obj = Object.create(null)
  map.forEach((v, k) => {
    obj[k] = v
  })
  return obj
}

// 初始化 Map
let initialData = {}
try {
  const raw = uni.getStorageSync(STORAGE_KEY)
  if (raw) {
    initialData = JSON.parse(raw)
  }
} catch (e) {
  // 解析失败忽略，使用空数据
  console.warn('[interaction] 解析本地缓存失败', e)
}

export const interactionMap = ref(objectToMap(initialData))

// 将最新数据写入本地存储
const saveToStorage = () => {
  try {
    uni.setStorageSync(STORAGE_KEY, JSON.stringify(mapToObject(interactionMap.value)))
  } catch (e) {
    console.warn('[interaction] 保存本地缓存失败', e)
  }
}

// 对外暴露方法
export const getInteraction = (contentId) => {
  return interactionMap.value.get(Number(contentId)) || {}
}

export const setInteraction = (contentId, data = {}) => {
  if (!contentId) return
  const id = Number(contentId)
  const prev = interactionMap.value.get(id) || {}
  interactionMap.value.set(id, { ...prev, ...data })
  saveToStorage()
}

export const clearInteractionCache = () => {
  interactionMap.value.clear()
  saveToStorage()
}

