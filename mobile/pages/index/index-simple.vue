<template>
  <view class="test-container">
    <text class="test-text">🎯 如果你看到这个，说明页面渲染正常！</text>
    <text class="test-info">当前时间: {{ currentTime }}</text>
    <button @click="testClick" type="primary">点击测试</button>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'

const currentTime = ref('')
const testClick = () => {
  uni.showToast({
    title: '按钮点击成功！',
    icon: 'success'
  })
}

onMounted(() => {
  currentTime.value = new Date().toLocaleString()
  console.log('=== 简单测试页面已加载 ===')
  console.log('当前时间:', currentTime.value)
})
</script>

<style scoped>
.test-container {
  padding: 100rpx 40rpx;
  text-align: center;
  background-color: #F8F8F8;
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.test-text {
  font-size: 36rpx;
  font-weight: bold;
  color: #4CAF50;
  margin-bottom: 40rpx;
  display: block;
}

.test-info {
  font-size: 28rpx;
  color: #666;
  margin-bottom: 60rpx;
  display: block;
}

button {
  width: 300rpx;
  height: 80rpx;
  line-height: 80rpx;
}
</style>

