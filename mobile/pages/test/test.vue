<template>
  <view class="test-page">
    <text class="test-text">这是测试页面</text>
    <text class="test-info">如果你看到这个，说明路由正常</text>
  </view>
</template>

<script>
export default {
  data() {
    return {}
  },
  onLoad() {
    console.log('测试页面加载')
  }
}
</script>

<style scoped>
.test-page {
  padding: 100rpx;
  background-color: #00FF00;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.test-text {
  font-size: 48rpx;
  color: #000;
  font-weight: bold;
  margin-bottom: 40rpx;
  display: block;
}

.test-info {
  font-size: 32rpx;
  color: #666;
  display: block;
}
</style>

