<template>
  <view id="app">
    <!-- 应用根组件 -->
  </view>
</template>

<script>
export default {
  onLaunch: function() {
    console.log('=== App 启动 ===')
    console.log('启动时间:', new Date().toLocaleString())
    // 应用启动时的初始化逻辑
    this.initApp()
  },
  onShow: function() {
    console.log('App Show')
  },
  onHide: function() {
    console.log('App Hide')
  },
  methods: {
    initApp() {
      console.log('=== 初始化应用 ===')
      // 检查登录状态
      const token = uni.getStorageSync('accessToken')
      console.log('Token 存在:', !!token)
      if (token) {
        // 已登录，可以刷新用户信息
        console.log('用户已登录')
      } else {
        console.log('用户未登录')
      }
      
      // 检查存储的用户信息
      const userInfo = uni.getStorageSync('userInfo')
      console.log('存储的用户信息:', userInfo)
    }
  }
}
</script>

<style lang="scss">
/* 引入全局样式 */
@import './styles/index.scss';

/* 全局样式 */
page {
  background-color: #F8F8F8;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', 'Roboto', 'Oxygen', 'Ubuntu', 'Cantarell', 'Fira Sans', 'Droid Sans', 'Helvetica Neue', sans-serif;
}

/* 主题变量 */
:root {
  --tw-primary: #2563EB;
  --tw-primary-hover: #1D4ED8;
  --tw-bg: #0B1020;
  --tw-bg-elevated: #111827;
  --tw-hover-bg: #1F2937;
  --tw-text: #F9FAFB;
  --tw-text-secondary: #9CA3AF;
  --tw-border: rgba(148, 163, 184, 0.4);
}

/* 通用工具类 */
.flex {
  display: flex;
}

.flex-column {
  display: flex;
  flex-direction: column;
}

.flex-center {
  display: flex;
  align-items: center;
  justify-content: center;
}

.flex-between {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.text-primary {
  color: var(--tw-primary);
}

.text-secondary {
  color: var(--tw-text-secondary);
}

.mt-10 {
  margin-top: 10rpx;
}

.mt-20 {
  margin-top: 20rpx;
}

.mb-10 {
  margin-bottom: 10rpx;
}

.mb-20 {
  margin-bottom: 20rpx;
}

.p-20 {
  padding: 20rpx;
}
</style>


