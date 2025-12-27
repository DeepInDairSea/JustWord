<template>
  <view class="tab-bar" :style="{ paddingBottom: safeAreaBottom + 'px' }">
    <view 
      v-for="item in tabs" 
      :key="item.pagePath"
      class="tab-item"
      :class="{ active: currentPath === item.pagePath }"
      @click="switchTab(item)"
    >
      <text class="tab-icon">{{ item.icon }}</text>
      <text class="tab-text">{{ item.text }}</text>
    </view>
  </view>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'

const props = defineProps({
  current: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['change'])

const safeAreaBottom = ref(0)
const currentPath = ref('')

const tabs = [
  {
    pagePath: '/pages/index/index',
    text: '首页',
    icon: '🏠'
  },
  {
    pagePath: '/pages/explore/explore',
    text: '发现',
    icon: '🔍'
  },
  {
    pagePath: '/pages/create/create',
    text: '发布',
    icon: '➕'
  },
  {
    pagePath: '/pages/messages/messages',
    text: '消息',
    icon: '💬'
  },
  {
    pagePath: '/pages/profile/profile',
    text: '我的',
    icon: '👤'
  }
]

const switchTab = (item) => {
  if (currentPath.value === item.pagePath) return
  
  currentPath.value = item.pagePath
  emit('change', item)
  
  uni.switchTab({
    url: item.pagePath,
    fail: () => {
      uni.reLaunch({
        url: item.pagePath
      })
    }
  })
}

onMounted(() => {
  // 获取安全区域高度
  const systemInfo = uni.getSystemInfoSync()
  safeAreaBottom.value = systemInfo.safeAreaInsets?.bottom || 0
  
  // 获取当前页面路径
  const pages = getCurrentPages()
  if (pages.length > 0) {
    const currentPage = pages[pages.length - 1]
    currentPath.value = '/' + currentPage.route
  }
  
  // 监听页面变化
  uni.onTabBarMidButtonTap(() => {
    // 中间按钮点击（发布）
    switchTab(tabs[2])
  })
})
</script>

<style lang="scss" scoped>
.tab-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  z-index: 1000;
  background-color: #ffffff;
  border-top: 1rpx solid #E5E5E5;
  display: flex;
  align-items: center;
  justify-content: space-around;
  padding: 10rpx 0;
}

.tab-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 10rpx 0;
  
  &.active {
    .tab-icon {
      transform: scale(1.1);
    }
    
    .tab-text {
      color: #2563EB;
      font-weight: 600;
    }
  }
}

.tab-icon {
  font-size: 44rpx;
  margin-bottom: 4rpx;
  transition: transform 0.2s;
}

.tab-text {
  font-size: 20rpx;
  color: #999;
  transition: color 0.2s;
}
</style>








