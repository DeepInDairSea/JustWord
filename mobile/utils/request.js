/**
 * 网络请求封装
 * 适配 uniapp 的 uni.request
 */

// 导入token检查工具
import { isTokenExpired } from './tokenHelper'

// 基础配置
// ⚠️ 重要：手机调试时，需要将 localhost 改为电脑的局域网 IP 地址
// 获取方法：在命令行运行 ipconfig，找到 IPv4 地址（通常是 192.168.x.x）
// 例如：http://192.168.0.105:8080/api
// 确保手机和电脑连接在同一个 WiFi 网络下

// 开发环境 API 地址
// ⚠️ 注意：后端服务运行在 7070 端口
const getBaseURL = () => {
  // #ifdef H5
  // H5 平台使用 localhost（Vite 代理会转发到后端）
  // return 'http://localhost:8080/api'  // 通过 Vite 代理转发到 7070
  // #endif
  
  // #ifdef APP-PLUS || MP
  // 手机端需要使用电脑的局域网 IP
  // 获取 IP 方法：Windows 运行 ipconfig，Mac/Linux 运行 ifconfig
  return 'http://192.168.0.105:7070/api'  // ⚠️ 已配置为你的电脑 IP
  // #endif
  
  // 默认返回（开发环境，避免使用生产地址）
  return 'http://192.168.0.105:7070/api'
}

const BASE_URL = getBaseURL()

// 启动时打印 API 地址（方便调试）
console.log('=== API 配置 ===')
console.log('BASE_URL:', BASE_URL)
console.log('⚠️ 如果是手机调试，请确保此地址是电脑的局域网 IP，不是 localhost')

// 检查URL是否为认证相关的接口（允许未登录访问）
const isAuthUrl = (url) => {
  if (!url) return false
  const authPaths = ['/auth/login', '/auth/register', '/auth/refresh', '/auth/logout']
  return authPaths.some(path => url.includes(path))
}

// 请求拦截器
const requestInterceptor = (config) => {
  console.log('=== 发送请求 ===')
  console.log('原始URL:', config.url)
  console.log('Method:', config.method)
  console.log('Data:', config.data)
  
  // 检查是否为认证相关接口
  const isAuth = isAuthUrl(config.url)
  
  // 如果不是认证接口，检查token状态
  if (!isAuth) {
    const token = uni.getStorageSync('accessToken')
    if (token) {
      // 检查token是否过期
      if (isTokenExpired(token)) {
        console.warn('Token已过期，禁止请求:', config.url)
        uni.hideLoading()
        uni.showModal({
          title: '需要登录',
          content: '请先登录后再进行操作',
          showCancel: false,
          confirmText: '立即登录',
          success: () => {
            uni.reLaunch({
              url: '/pages/login/login'
            })
          }
        })
        throw new Error('Token已过期')
      }
    } else {
      // 没有token
      console.warn('未登录，禁止请求:', config.url)
      uni.hideLoading()
      uni.showModal({
        title: '需要登录',
        content: '请先登录后再进行操作',
        showCancel: false,
        confirmText: '立即登录',
        success: () => {
          uni.reLaunch({
            url: '/pages/login/login'
          })
        }
      })
      throw new Error('未登录')
    }
  }
  
  // 添加 token（对于认证接口，如果有token也可以传递，但非必需）
  const token = uni.getStorageSync('accessToken')
  if (token && !isTokenExpired(token)) {
    config.header = config.header || {}
    config.header['Authorization'] = `Bearer ${token}`
    console.log('Token 已添加到请求头')
  } else if (token) {
    console.warn('Token已过期，未添加到请求头')
  } else {
    console.log('未找到 Token')
  }

  // 添加用户 ID
  try {
    const userInfoStr = uni.getStorageSync('userInfo')
    if (userInfoStr) {
      let userInfo = userInfoStr
      // 如果是字符串，尝试解析
      if (typeof userInfoStr === 'string') {
        try {
          userInfo = JSON.parse(userInfoStr)
        } catch (e) {
          console.warn('解析用户信息失败:', e)
        }
      }
      
      const userId = userInfo?.id || userInfo?.userId
      if (userId) {
        config.header = config.header || {}
        config.header['X-User-Id'] = String(userId)
        config.header['user-id'] = String(userId)
        config.header['user-Id'] = String(userId)
        console.log('用户 ID 已添加:', userId)
      } else {
        console.warn('用户信息中没有找到 ID，userInfo:', userInfo)
      }
    } else {
      console.warn('未找到用户信息')
    }
  } catch (e) {
    console.error('获取用户信息失败:', e)
  }

  console.log('请求头:', config.header)

  // 显示加载提示
  if (config.loading !== false) {
    uni.showLoading({
      title: config.loadingText || '加载中...',
      mask: true
    })
  }

  return config
}

// 响应拦截器
const responseInterceptor = async (response) => {
  console.log('=== 收到响应 ===')
  console.log('状态码:', response.statusCode)
  console.log('响应数据:', response.data)
  
  // 隐藏加载提示
  uni.hideLoading()

  const { statusCode, data } = response

  // HTTP 状态码检查
  if (statusCode !== 200) {
    console.error('HTTP 错误:', statusCode)
    
    // 401 未授权 - 对于某些接口可能是正常的（如未登录用户访问需要登录的接口）
    // 不在这里统一处理，让业务层决定如何处理
    if (statusCode === 401) {
      console.warn('401 未授权，可能是未登录用户访问需要登录的接口')
      // 不显示错误提示，让业务层处理
    } else {
      // 其他错误才显示提示
      uni.showToast({
        title: `请求失败: ${statusCode}`,
        icon: 'none',
        duration: 2000
      })
    }
    
    return Promise.reject(new Error(`HTTP Error: ${statusCode}`))
  }


  // 业务状态码检查
  if (data && typeof data === 'object') {
    // 如果响应数据没有 code 字段，直接返回
    if (data.code === undefined || data.code === null) {
      return Promise.resolve({ data })
    }

    // 处理业务错误
    if (data.code !== 200 && data.code !== 0) {
      const message = data.message || data.msg || '请求失败'
      console.error('业务错误:', {
        code: data.code,
        message: message,
        data: data
      })
      
      // 401 未授权，跳转登录（仅当用户已登录时）
      if (data.code === 401) {
        const token = uni.getStorageSync('accessToken')
        if (token) {
          // 用户已登录但 token 失效，尝试刷新token
          try {
            const { useUserStore } = await import('../stores/user')
            const userStore = useUserStore()
            const refreshResult = await userStore.refreshTokenAction()
            if (!refreshResult.success) {
              // 刷新失败，清除登录信息并跳转登录页
              console.log('Token 失效且刷新失败，清除登录信息并跳转登录页')
              await userStore.logout()
            } else {
              // 刷新成功，重试原请求
              console.log('Token 刷新成功')
            }
          } catch (error) {
            console.error('刷新token失败:', error)
            // 刷新失败，清除登录信息并跳转登录页
            const { useUserStore } = await import('../stores/user')
            const userStore = useUserStore()
            await userStore.logout()
          }
          return Promise.reject(new Error('未授权，请重新登录'))
        } else {
          // 用户未登录，这是正常的，不跳转登录页
          console.log('用户未登录，401 错误是正常的')
          return Promise.reject(new Error('未授权'))
        }
      }

      uni.showToast({
        title: message,
        icon: 'none',
        duration: 2000
      })

      return Promise.reject(new Error(message))
    }

    // 成功返回数据
    console.log('请求成功，返回数据:', data)
    return Promise.resolve({ data: data.data || data })
  }

  return Promise.resolve({ data })
}

// 错误处理
const errorHandler = (error) => {
  console.error('=== 请求错误 ===')
  console.error('错误对象:', error)
  console.error('错误信息:', error.message || error.errMsg)
  console.error('错误详情:', {
    message: error.message,
    errMsg: error.errMsg,
    statusCode: error.statusCode,
    data: error.data
  })
  
  uni.hideLoading()
  
  let message = '网络请求失败'
  let showToast = true
  
  // 根据错误类型提供更友好的提示
  if (error.errMsg) {
    if (error.errMsg.includes('abort') || error.errMsg.includes('fail abort')) {
      message = '网络连接中断，请检查网络后重试'
    } else if (error.errMsg.includes('timeout')) {
      message = '请求超时，请稍后重试'
    } else if (error.errMsg.includes('fail')) {
      message = '网络请求失败，请检查网络连接'
    } else {
      message = error.errMsg
    }
  } else if (error.message) {
    message = error.message
  }
  
  // 对于网络错误，不显示toast，避免频繁弹窗
  if (error.statusCode === -1 || (error.errMsg && error.errMsg.includes('abort'))) {
    // 网络错误不显示toast，由调用方决定是否显示
    showToast = false
  }

  if (showToast) {
    uni.showToast({
      title: message.length > 20 ? '网络请求失败' : message,
      icon: 'none',
      duration: 2000
    })
  }

  return Promise.reject(error)
}

/**
 * 请求方法
 */
const request = (options = {}) => {
  return new Promise((resolve, reject) => {
    // 先检查认证状态（如果不是认证接口）
    const isAuth = isAuthUrl(options.url)
    if (!isAuth) {
      const token = uni.getStorageSync('accessToken')
      
      // 使用顶部已导入的 isTokenExpired 函数
      if (!token || isTokenExpired(token)) {
        console.warn('Token无效或已过期，禁止请求:', options.url)
        uni.hideLoading()
        uni.showModal({
          title: '需要登录',
          content: '请先登录后再进行操作',
          showCancel: false,
          confirmText: '立即登录',
          success: () => {
            // 跳转到登录页
            uni.reLaunch({
              url: '/pages/login/login'
            })
          }
        })
        return reject(new Error('未登录或token已过期'))
      }
    }
    
    // 处理配置
    let finalUrl = options.url
    
    // 如果URL已经是完整URL（以http开头），直接使用
    if (finalUrl.startsWith('http://') || finalUrl.startsWith('https://')) {
      console.log('最终URL（完整URL）:', finalUrl)
    } else {
      // 如果URL已经包含BASE_URL，先清理
      if (finalUrl.includes(BASE_URL)) {
        finalUrl = finalUrl.replace(BASE_URL, '')
      }
      
      // 确保URL以/开头
      if (!finalUrl.startsWith('/')) {
        finalUrl = '/' + finalUrl
      }
      
      // 确保BASE_URL不以/结尾
      let baseUrl = BASE_URL
      if (baseUrl.endsWith('/')) {
        baseUrl = baseUrl.slice(0, -1)
      }
      
      // 如果BASE_URL已经包含/api，且URL也以/api开头，则去掉URL的/api前缀
      if (baseUrl.includes('/api') && finalUrl.startsWith('/api/')) {
        finalUrl = finalUrl.replace(/^\/api/, '')
      }
      
      finalUrl = baseUrl + finalUrl
      console.log('最终URL（拼接后）:', finalUrl)
    }
    
    const config = {
      url: finalUrl,
      method: options.method || 'GET',
      data: options.data || {},
      header: {
        'Content-Type': 'application/json',
        ...options.header
      },
      timeout: options.timeout || 30000, // 增加超时时间到30秒
      loading: options.loading,
      loadingText: options.loadingText,
      // 添加重试配置
      enableHttp2: false,
      sslVerify: false // 开发环境可以关闭SSL验证
    }

    // 请求拦截
    let finalConfig
    try {
      finalConfig = requestInterceptor(config)
    } catch (error) {
      // 拦截器抛出错误（如未登录或token过期），直接拒绝请求
      return reject(error)
    }

    // 发送请求（带重试机制）
    const sendRequest = (retryCount = 0) => {
      uni.request({
        ...finalConfig,
        success: (response) => {
          responseInterceptor(response)
            .then(resolve)
            .catch(reject)
        },
        fail: (error) => {
          // 如果是网络错误且重试次数未达到上限，则重试
          const isNetworkError = error.errMsg && (
            error.errMsg.includes('fail') || 
            error.errMsg.includes('abort') ||
            error.errMsg.includes('timeout') ||
            error.statusCode === -1
          )
          
          if (isNetworkError && retryCount < 2) {
            console.log(`请求失败，正在重试 (${retryCount + 1}/2):`, finalConfig.url)
            setTimeout(() => {
              sendRequest(retryCount + 1)
            }, 1000 * (retryCount + 1)) // 递增延迟：1秒、2秒
          } else {
            errorHandler(error).catch(reject)
          }
        }
      })
    }
    
    sendRequest()
  })
}

// 便捷方法
export default {
  get: (url, params = {}, options = {}) => {
    return request({
      url: url + (Object.keys(params).length > 0 ? '?' + Object.keys(params).map(key => `${key}=${encodeURIComponent(params[key])}`).join('&') : ''),
      method: 'GET',
      ...options
    })
  },
  post: (url, data = {}, options = {}) => {
    return request({
      url,
      method: 'POST',
      data,
      ...options
    })
  },
  put: (url, data = {}, options = {}) => {
    return request({
      url,
      method: 'PUT',
      data,
      ...options
    })
  },
  delete: (url, params = {}, options = {}) => {
    return request({
      url: url + (Object.keys(params).length > 0 ? '?' + Object.keys(params).map(key => `${key}=${encodeURIComponent(params[key])}`).join('&') : ''),
      method: 'DELETE',
      ...options
    })
  }
}


