<template>
  <view class="profile-container">
    <view class="header">
      <image 
        class="avatar" 
        :src="userStore.user?.avatar || '/static/default-avatar.png'" 
        mode="aspectFill"
      />
      <text class="nickname">{{ userStore.user?.nickname || '未登录' }}</text>
      <text class="username">@{{ userStore.user?.username || '' }}</text>
    </view>

    <view class="menu-list">
      <view class="menu-item" @click="goToUserCenter">
        <text class="menu-icon">👤</text>
        <text class="menu-text">我的主页</text>
        <text class="menu-arrow">></text>
      </view>
      <view class="menu-item" @click="goToSettings">
        <text class="menu-icon">⚙️</text>
        <text class="menu-text">设置</text>
        <text class="menu-arrow">></text>
      </view>
      <view class="menu-item" v-if="userStore.isLoggedIn" @click="handleLogout">
        <text class="menu-icon">🚪</text>
        <text class="menu-text">退出登录</text>
        <text class="menu-arrow">></text>
      </view>
      <view class="menu-item" v-else @click="goToLogin">
        <text class="menu-icon">🔑</text>
        <text class="menu-text">登录</text>
        <text class="menu-arrow">></text>
      </view>
    </view>
  </view>
</template>

<script setup>
import { useUserStore } from '../../stores/user'

const userStore = useUserStore()

const goToUserCenter = () => {
  if (!userStore.isLoggedIn) {
    uni.showToast({
      title: '请先登录',
      icon: 'none'
    })
    return
  }
  uni.navigateTo({
    url: `/pages/user-center/user-center?userId=${userStore.user.id}`
  })
}

const goToSettings = () => {
  uni.navigateTo({
    url: '/pages/settings/settings'
  })
}

const goToLogin = () => {
  uni.navigateTo({
    url: '/pages/login/login'
  })
}

const handleLogout = () => {
  uni.showModal({
    title: '确认退出',
    content: '是否保存登录信息？保存后下次可直接登录，不保存将清除所有登录信息。',
    confirmText: '保存',
    cancelText: '不保存',
    success: (res) => {
      if (res.confirm) {
        // 保存登录信息：续期token，不清除token
        userStore.logout(true)
      } else {
        // 不保存登录信息：删除token
        userStore.logout(false)
      }
    }
  })
}
</script>

<style lang="scss" scoped>
.profile-container {
  min-height: 100vh;
  background-color: #F8F8F8;
}

.header {
  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%);
  padding: 60rpx 40rpx;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.avatar {
  width: 160rpx;
  height: 160rpx;
  border-radius: 50%;
  margin-bottom: 20rpx;
  border: 4rpx solid #ffffff;
}

.nickname {
  font-size: 36rpx;
  font-weight: bold;
  color: #ffffff;
  margin-bottom: 10rpx;
}

.username {
  font-size: 28rpx;
  color: rgba(255, 255, 255, 0.8);
}

.menu-list {
  margin-top: 20rpx;
  background-color: #ffffff;
}

.menu-item {
  display: flex;
  align-items: center;
  padding: 30rpx 40rpx;
  border-bottom: 1rpx solid #F5F5F5;
}

.menu-icon {
  font-size: 40rpx;
  margin-right: 20rpx;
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


