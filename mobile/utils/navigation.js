/**
 * 导航工具类
 * 统一管理页面导航、状态栏、底部栏等
 */

/**
 * 设置状态栏样式
 * @param {Object} options 配置选项
 */
export const setStatusBarStyle = (options = {}) => {
  const {
    style = 'dark', // 'light' | 'dark'
    backgroundColor = '#ffffff',
    title = ''
  } = options

  // 设置状态栏样式
  // #ifdef APP-PLUS
  plus.navigator.setStatusBarStyle(style)
  plus.navigator.setStatusBarBackground(backgroundColor)
  // #endif

  // #ifdef H5
  // H5 平台可以通过 meta 标签设置
  // #endif

  // 设置导航栏标题
  if (title) {
    uni.setNavigationBarTitle({
      title: title
    })
  }
}

/**
 * 显示自定义导航栏
 * @param {Object} options 配置选项
 */
export const showCustomNavigationBar = (options = {}) => {
  const {
    title = '',
    showBack = true,
    backgroundColor = '#ffffff',
    textColor = '#000000'
  } = options

  // #ifdef APP-PLUS || H5
  uni.setNavigationBarColor({
    frontColor: textColor,
    backgroundColor: backgroundColor,
    animation: {
      duration: 400,
      timingFunc: 'easeIn'
    }
  })
  // #endif

  if (title) {
    uni.setNavigationBarTitle({
      title: title
    })
  }
}

/**
 * 隐藏导航栏
 */
export const hideNavigationBar = () => {
  // #ifdef APP-PLUS
  plus.navigator.setFullscreen(true)
  // #endif

  // #ifdef H5
  // H5 平台可以通过 CSS 隐藏
  // #endif
}

/**
 * 显示导航栏
 */
export const showNavigationBar = () => {
  // #ifdef APP-PLUS
  plus.navigator.setFullscreen(false)
  // #endif
}

/**
 * 设置底部安全区域
 */
export const getSafeAreaInsets = () => {
  const systemInfo = uni.getSystemInfoSync()
  return {
    top: systemInfo.statusBarHeight || 0,
    bottom: systemInfo.safeAreaInsets?.bottom || 0,
    left: systemInfo.safeAreaInsets?.left || 0,
    right: systemInfo.safeAreaInsets?.right || 0
  }
}

/**
 * 获取状态栏高度
 */
export const getStatusBarHeight = () => {
  const systemInfo = uni.getSystemInfoSync()
  return systemInfo.statusBarHeight || 0
}

/**
 * 统一页面返回处理
 * @param {Object} options 配置选项
 */
export const handlePageBack = (options = {}) => {
  const {
    delta = 1,
    fallbackUrl = '/pages/index/index'
  } = options

  uni.navigateBack({
    delta: delta,
    fail: () => {
      // 如果无法返回，跳转到指定页面
      if (fallbackUrl) {
        uni.reLaunch({
          url: fallbackUrl
        })
      }
    }
  })
}

/**
 * 统一页面跳转
 * @param {String} url 页面路径
 * @param {Object} options 配置选项
 */
export const navigateTo = (url, options = {}) => {
  const {
    type = 'navigateTo', // 'navigateTo' | 'redirectTo' | 'reLaunch' | 'switchTab'
    params = {},
    failCallback
  } = options

  // 构建完整URL
  let fullUrl = url
  if (Object.keys(params).length > 0) {
    const queryString = Object.keys(params)
      .map(key => `${key}=${encodeURIComponent(params[key])}`)
      .join('&')
    fullUrl = `${url}?${queryString}`
  }

  // 判断是否是 tabBar 页面
  const tabBarPages = [
    '/pages/index/index',
    '/pages/explore/explore',
    '/pages/create/create',
    '/pages/messages/messages',
    '/pages/profile/profile'
  ]

  const isTabBarPage = tabBarPages.some(page => url.startsWith(page))

  // 根据类型跳转
  if (type === 'switchTab' || isTabBarPage) {
    uni.switchTab({
      url: url,
      fail: (err) => {
        console.error('switchTab 失败:', err)
        if (failCallback) {
          failCallback(err)
        } else {
          uni.reLaunch({
            url: url
          })
        }
      }
    })
  } else if (type === 'redirectTo') {
    uni.redirectTo({
      url: fullUrl,
      fail: (err) => {
        console.error('redirectTo 失败:', err)
        if (failCallback) {
          failCallback(err)
        }
      }
    })
  } else if (type === 'reLaunch') {
    uni.reLaunch({
      url: fullUrl,
      fail: (err) => {
        console.error('reLaunch 失败:', err)
        if (failCallback) {
          failCallback(err)
        }
      }
    })
  } else {
    uni.navigateTo({
      url: fullUrl,
      fail: (err) => {
        console.error('navigateTo 失败:', err)
        if (failCallback) {
          failCallback(err)
        }
      }
    })
  }
}

/**
 * 统一页面配置
 */
export const pageConfig = {
  // 默认导航栏配置
  defaultNavigationBar: {
    backgroundColor: '#ffffff',
    textColor: '#000000',
    borderColor: '#E5E5E5'
  },
  
  // TabBar 配置
  tabBar: {
    backgroundColor: '#ffffff',
    selectedColor: '#2563EB',
    color: '#999999',
    borderStyle: 'black'
  },
  
  // 状态栏配置
  statusBar: {
    style: 'dark',
    backgroundColor: '#ffffff'
  }
}








