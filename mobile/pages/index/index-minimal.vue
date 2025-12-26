<template>
  <view class="minimal-container">
    <text class="minimal-text">🎯 测试页面</text>
    <text class="minimal-info">如果你看到这个，说明页面渲染正常</text>
    <text class="minimal-time">加载时间: {{ loadTime }}</text>
  </view>
</template>

<script>
export default {
  data() {
    return {
      message: '页面已加载',
      loadTime: ''
    }
  },
  onLoad() {
    console.log('=== 页面 onLoad ===')
    const now = new Date().toLocaleString()
    this.loadTime = now
    console.log('当前时间:', now)
    console.log('页面数据:', this.message)
    try {
      uni.showToast({
        title: '页面加载成功',
        icon: 'success',
        duration: 2000
      })
    } catch (e) {
      console.error('显示 Toast 失败:', e)
    }
  },
  onReady() {
    console.log('页面 onReady')
  },
  onShow() {
    console.log('页面 onShow')
  },
  mounted() {
    console.log('页面 mounted')
  }
}
</script>

<style>
.minimal-container {
  padding: 100rpx;
  background-color: #FF0000;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
}

.minimal-text {
  font-size: 48rpx;
  color: #FFFFFF;
  font-weight: bold;
  margin-bottom: 40rpx;
  display: block;
}

.minimal-info {
  font-size: 32rpx;
  color: #FFFFFF;
  margin-bottom: 20rpx;
  display: block;
}

.minimal-time {
  font-size: 28rpx;
  color: #FFFF00;
  display: block;
}
</style>

