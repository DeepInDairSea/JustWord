<template>
  <view 
    class="sidebar-overlay" 
    v-if="visible"
    @click="closeSidebar"
  >
    <view 
      class="sidebar" 
      :class="{ 'sidebar-open': visible }"
      @click.stop
    >
      <view class="sidebar-header">
        <image 
          class="sidebar-avatar" 
          :src="userStore.user?.avatar || '/static/default-avatar.png'" 
          mode="aspectFill"
        />
        <view class="sidebar-user-info">
          <text class="sidebar-nickname">{{ userStore.user?.nickname || '未登录' }}</text>
          <text class="sidebar-username">@{{ userStore.user?.username || '' }}</text>
        </view>
        <view class="sidebar-close" @click="closeSidebar">
          <text class="close-icon">×</text>
        </view>
      </view>
      
      <view class="sidebar-menu">
        <view 
          v-for="item in menuItems" 
          :key="item.path"
          class="sidebar-menu-item"
          @click="handleMenuClick(item)"
        >
          <text class="menu-icon">{{ item.icon }}</text>
          <text class="menu-text">{{ item.text }}</text>
          <text class="menu-arrow">></text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useUserStore } from '../../stores/user'

const props = defineProps({
  visible: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['update:visible', 'close'])

const userStore = useUserStore()

const menuItems = computed(() => {
  const items = [
    {
      path: '/pages/index/index',
      text: '首页',
      icon: '🏠'
    },
    {
      path: '/pages/explore/explore',
      text: '发现',
      icon: '🔍'
    },
    {
      path: '/pages/messages/messages',
      text: '消息',
      icon: '💬'
    }
  ]
  
  if (userStore.isLoggedIn) {
    items.push(
      {
        path: '/pages/user-center/user-center',
        text: '我的主页',
        icon: '👤',
        params: { userId: userStore.user?.id }
      },
      {
        path: '/pages/settings/settings',
        text: '设置',
        icon: '⚙️'
      }
    )
  } else {
    items.push({
      path: '/pages/login/login',
      text: '登录',
      icon: '🔑'
    })
  }
  
  return items
})

const closeSidebar = () => {
  emit('update:visible', false)
  emit('close')
}

const handleMenuClick = (item) => {
  closeSidebar()
  
  if (item.path.startsWith('/pages/')) {
    const url = item.params 
      ? `${item.path}?${Object.keys(item.params).map(key => `${key}=${item.params[key]}`).join('&')}`
      : item.path
      
    // 判断是否是 tabBar 页面
    const tabBarPages = ['/pages/index/index', '/pages/explore/explore', '/pages/create/create', '/pages/messages/messages', '/pages/profile/profile']
    
    if (tabBarPages.includes(item.path)) {
      uni.switchTab({
        url: item.path,
        fail: () => {
          uni.reLaunch({
            url: item.path
          })
        }
      })
    } else {
      uni.navigateTo({
        url: url,
        fail: () => {
          uni.reLaunch({
            url: url
          })
        }
      })
    }
  }
}
</script>

<style lang="scss" scoped>
.sidebar-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 2000;
  background-color: rgba(0, 0, 0, 0.5);
  transition: opacity 0.3s;
}

.sidebar {
  position: fixed;
  top: 0;
  left: 0;
  bottom: 0;
  width: 600rpx;
  max-width: 80%;
  background-color: #ffffff;
  transform: translateX(-100%);
  transition: transform 0.3s;
  z-index: 2001;
  
  &.sidebar-open {
    transform: translateX(0);
  }
}

.sidebar-header {
  display: flex;
  align-items: center;
  padding: 40rpx 30rpx;
  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%);
  position: relative;
}

.sidebar-avatar {
  width: 120rpx;
  height: 120rpx;
  border-radius: 8rpx;
  margin-right: 20rpx;
  border: 2rpx solid #ffffff;
}

.sidebar-user-info {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.sidebar-nickname {
  font-size: 32rpx;
  font-weight: bold;
  color: #ffffff;
  margin-bottom: 8rpx;
}

.sidebar-username {
  font-size: 24rpx;
  color: rgba(255, 255, 255, 0.8);
}

.sidebar-close {
  position: absolute;
  top: 20rpx;
  right: 20rpx;
  width: 60rpx;
  height: 60rpx;
  display: flex;
  align-items: center;
  justify-content: center;
}

.close-icon {
  font-size: 48rpx;
  color: #ffffff;
  font-weight: bold;
}

.sidebar-menu {
  padding: 20rpx 0;
}

.sidebar-menu-item {
  display: flex;
  align-items: center;
  padding: 30rpx;
  border-bottom: 1rpx solid #F5F5F5;
  
  &:active {
    background-color: #F5F5F5;
  }
}

.menu-icon {
  font-size: 36rpx;
  margin-right: 20rpx;
  width: 50rpx;
  text-align: center;
}

.menu-text {
  flex: 1;
  font-size: 30rpx;
  color: #333;
}

.menu-arrow {
  font-size: 28rpx;
  color: #999;
}
</style>








