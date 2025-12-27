<template>
  <view class="navigation-bar" :style="{ paddingTop: statusBarHeight + 'px' }">
    <view class="nav-content">
      <!-- 返回按钮 -->
      <view v-if="showBack" class="nav-left" @click="handleBack">
        <text class="back-icon">←</text>
      </view>
      <view v-else class="nav-left-placeholder"></view>
      
      <!-- 标题 -->
      <view class="nav-center">
        <text class="nav-title">{{ title }}</text>
      </view>
      
      <!-- 右侧操作 -->
      <view class="nav-right">
        <slot name="right"></slot>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'

const props = defineProps({
  title: {
    type: String,
    default: ''
  },
  showBack: {
    type: Boolean,
    default: true
  }
})

const emit = defineEmits(['back'])

const statusBarHeight = ref(0)

const handleBack = () => {
  emit('back')
  uni.navigateBack({
    fail: () => {
      // 如果无法返回，跳转到首页
      uni.reLaunch({
        url: '/pages/index/index'
      })
    }
  })
}

onMounted(() => {
  // 获取状态栏高度
  const systemInfo = uni.getSystemInfoSync()
  statusBarHeight.value = systemInfo.statusBarHeight || 0
})
</script>

<style lang="scss" scoped>
.navigation-bar {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  background-color: #ffffff;
  border-bottom: 1rpx solid #E5E5E5;
}

.nav-content {
  display: flex;
  align-items: center;
  height: 88rpx;
  padding: 0 20rpx;
}

.nav-left,
.nav-left-placeholder {
  width: 80rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-left {
  .back-icon {
    font-size: 40rpx;
    color: #333;
    font-weight: bold;
  }
}

.nav-center {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.nav-title {
  font-size: 36rpx;
  font-weight: 600;
  color: #333;
}

.nav-right {
  width: 80rpx;
  display: flex;
  align-items: center;
  justify-content: flex-end;
}
</style>








