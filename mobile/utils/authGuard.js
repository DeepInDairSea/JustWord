/**
 * 登录拦截器
 * 用于检查用户登录状态，拦截需要登录的操作
 */

import { useUserStore } from '../stores/user'
import { isTokenExpired } from './tokenHelper'

/**
 * 检查是否需要登录
 * @param {String} action 操作类型
 * @returns {Boolean} true表示需要登录，false表示不需要
 */
const requiresLogin = (action) => {
  const loginRequiredActions = [
    'publish',           // 发布内容
    'like',              // 点赞
    'favorite',          // 收藏
    'follow',            // 关注
    'sendMessage',       // 发送私信
    'viewPersonalData',  // 查看个人数据页（我的关注/粉丝/收藏）
    'editProfile',       // 编辑资料
    'enterMessages',     // 进入私信列表页
    'chatSpeak'          // 大厅聊天发言
  ]
  
  return loginRequiredActions.includes(action)
}

/**
 * 检查是否为游客允许的操作
 * @param {String} action 操作类型
 * @returns {Boolean} true表示允许游客访问
 */
const allowsGuest = (action) => {
  const guestAllowedActions = [
    'browseContent',     // 浏览公开内容流
    'chatReadOnly'       // 大厅聊天只读模式
  ]
  
  return guestAllowedActions.includes(action)
}

/**
 * 检查登录状态并拦截
 * @param {String} action 操作类型
 * @param {Function} callback 登录成功后的回调函数
 * @returns {Promise<Boolean>} true表示已登录或不需要登录，false表示需要登录
 */
export const checkLoginAndIntercept = async (action, callback = null) => {
  const userStore = useUserStore()
  
  // 如果操作允许游客访问，直接返回true
  if (allowsGuest(action)) {
    return true
  }
  
  // 如果操作不需要登录，直接返回true
  if (!requiresLogin(action)) {
    return true
  }
  
  // 检查是否已登录
  if (!userStore.isLoggedIn) {
    showLoginModal(action, callback)
    return false
  }
  
  // 检查token是否过期
  const token = userStore.token
  if (isTokenExpired(token)) {
    // 尝试刷新token
    const refreshResult = await userStore.refreshTokenAction()
    if (!refreshResult.success) {
      // 刷新失败，跳转登录
      showLoginModal(action, callback)
      return false
    }
  }
  
  return true
}

/**
 * 显示登录提示弹窗
 * @param {String} action 操作类型
 * @param {Function} callback 登录成功后的回调函数
 */
const showLoginModal = (action, callback) => {
  const actionNames = {
    'publish': '发布内容',
    'like': '点赞',
    'favorite': '收藏',
    'follow': '关注',
    'sendMessage': '发送私信',
    'viewPersonalData': '查看个人数据',
    'editProfile': '编辑资料',
    'enterMessages': '进入私信列表',
    'chatSpeak': '大厅聊天发言'
  }
  
  const actionName = actionNames[action] || '此操作'
  
  uni.showModal({
    title: '需要登录',
    content: `${actionName}需要登录，是否前往登录？`,
    confirmText: '立即登录',
    cancelText: '取消',
    success: (res) => {
      if (res.confirm) {
        uni.navigateTo({
          url: '/pages/login/login'
        })
      }
    }
  })
}

/**
 * 执行登录后的回调
 */
export const executeLoginCallback = () => {
  try {
    // 之前会从本地读取字符串形式的回调并通过 eval 执行
    // 出于安全和兼容考虑，去掉 eval，只清理旧数据
    if (uni.getStorageSync('justword:login_callback')) {
      uni.removeStorageSync('justword:login_callback')
    }
  } catch (error) {
    console.error('执行登录回调失败:', error)
  }
}

export default {
  checkLoginAndIntercept,
  executeLoginCallback
}

