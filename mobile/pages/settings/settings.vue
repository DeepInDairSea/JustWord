<template>
  <view class="settings-container">
    <view class="menu-list">
      <view class="menu-item">
        <text class="menu-text">清除缓存</text>
        <text class="menu-value" @click="clearCache">点击清除</text>
      </view>
      <view class="menu-item">
        <text class="menu-text">关于只言</text>
        <text class="menu-value">v1.0.0</text>
      </view>
    </view>
  </view>
</template>

<script setup>
const clearCache = () => {
  uni.showModal({
    title: '提示',
    content: '确定要清除缓存吗？',
    success: (res) => {
      if (res.confirm) {
        // 清除缓存逻辑
        uni.showToast({
          title: '缓存已清除',
          icon: 'success'
        })
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.settings-container {
  min-height: 100vh;
  background-color: #F8F8F8;
  padding: 20rpx;
}

.menu-list {
  background-color: #ffffff;
  border-radius: 16rpx;
}

.menu-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 30rpx 40rpx;
  border-bottom: 1rpx solid #F5F5F5;
}

.menu-text {
  font-size: 30rpx;
  color: #333;
}

.menu-value {
  font-size: 28rpx;
  color: #999;
}
</style>


