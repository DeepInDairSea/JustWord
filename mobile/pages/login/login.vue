<template>
  <view class="login-container" @click="handleContainerClick">
    <view class="login-box" :class="{ 'collapsed': isFormCollapsed }">
      <!-- Logo区域 -->
      <view class="logo-section" :class="{ 'logo-small': isFormCollapsed }">
        <text class="logo-text" :class="{ 'logo-text-small': isFormCollapsed }">只言</text>
        <text v-if="!isFormCollapsed" class="slogan">随时记下灵感</text>
      </view>

      <!-- 用户头像（选择用户后显示） -->
      <view v-if="selectedUserAvatar" class="selected-avatar" :class="{ 'avatar-small': isFormCollapsed }">
        <image :src="selectedUserAvatar" mode="aspectFill" class="avatar-img" />
      </view>

      <!-- 表单区域 -->
      <view class="form" :class="{ 'form-collapsed': isFormCollapsed }">
        <!-- 用户名输入框 -->
        <view class="input-group">
          <view class="username-wrapper">
            <input 
              class="input" 
              type="text" 
              placeholder="用户名" 
              v-model="username"
              maxlength="20"
              @focus="handleUsernameFocus"
              @blur="handleUsernameBlur"
            />
            <view 
              v-if="userList.length > 0"
              class="dropdown-btn"
              @click.stop="toggleUserList"
            >
              <text class="dropdown-icon">{{ showUserList ? '^' : '⌄' }}</text>
            </view>
          </view>
          
          <!-- 用户列表（下拉显示） -->
          <view v-if="showUserList && userList.length > 0" class="user-list" @click.stop>
            <view 
              v-for="(user, index) in userList" 
              :key="index"
              class="user-item"
              @click="selectUser(user)"
            >
              <image :src="user.avatar || '/static/default-avatar.png'" mode="aspectFill" class="user-avatar" />
              <text class="user-name">{{ user.nickname || user.username }}</text>
            </view>
          </view>
        </view>

        <!-- 密码输入框 -->
        <view class="input-group">
          <input 
            class="input" 
            type="password" 
            placeholder="密码" 
            v-model="password"
            maxlength="20"
            @focus="handlePasswordFocus"
            @blur="handlePasswordBlur"
          />
        </view>

        <!-- 记住密码（折叠时隐藏） -->
        <view v-if="!isFormCollapsed" class="remember-password">
          <checkbox-group @change="handleRememberChange">
            <label class="checkbox-label">
              <checkbox value="remember" :checked="rememberPassword" />
              <text class="checkbox-text">记住密码</text>
            </label>
          </checkbox-group>
        </view>

        <!-- 登录按钮 -->
        <button 
          class="btn-primary" 
          @click.stop="handleLogin" 
          :loading="loading"
        >
          {{ loading ? '登录中...' : '登录' }}
        </button>

        <!-- 注册链接（折叠时隐藏） -->
        <view v-if="!isFormCollapsed" class="footer">
          <text class="link" @click.stop="goToRegister">还没有账号？立即注册</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useUserStore } from '../../stores/user'
import { onLoad } from '@dcloudio/uni-app'
import { getAllUserInfos, getPassword, getLastUsername, deletePassword } from '../../utils/userStorage'

const userStore = useUserStore()

const username = ref('')
const password = ref('')
const loading = ref(false)
const rememberPassword = ref(true)
const userList = ref([])
const showUserList = ref(false)
const isFormCollapsed = ref(false)
const selectedUserAvatar = ref('')

// 加载用户列表
const loadUserList = () => {
  userList.value = getAllUserInfos()
  
  // 加载最后使用的用户
  const lastUsername = getLastUsername()
  if (lastUsername) {
    const lastUser = userList.value.find(u => u.username === lastUsername)
    if (lastUser) {
      username.value = lastUser.username
      selectedUserAvatar.value = lastUser.avatar || '/static/default-avatar.png'
      if (lastUser.password) {
        password.value = lastUser.password
      }
    }
  }
}

// 切换用户列表显示
const toggleUserList = () => {
  showUserList.value = !showUserList.value
  // 点击下拉框时，如果表单已折叠则展开
  if (showUserList.value && isFormCollapsed.value) {
    isFormCollapsed.value = false
  }
}

// 选择用户
const selectUser = (user) => {
  username.value = user.username
  selectedUserAvatar.value = user.avatar || '/static/default-avatar.png'
  
  if (user.password) {
    password.value = user.password
  } else {
    password.value = ''
  }
  
  showUserList.value = false
}

// 用户名输入框获得焦点
const handleUsernameFocus = () => {
  if (isFormCollapsed.value) {
    isFormCollapsed.value = false
  }
}

// 用户名输入框失去焦点
const handleUsernameBlur = () => {
  // 延迟隐藏用户列表，给点击时间
  setTimeout(() => {
    showUserList.value = false
  }, 200)
}

// 密码输入框获得焦点
const handlePasswordFocus = () => {
  isFormCollapsed.value = true
}

// 密码输入框失去焦点
const handlePasswordBlur = () => {
  // 延迟展开表单
  setTimeout(() => {
    isFormCollapsed.value = false
  }, 300)
}

// 点击容器空白处
const handleContainerClick = () => {
  if (isFormCollapsed.value) {
    isFormCollapsed.value = false
  }
  if (showUserList.value) {
    showUserList.value = false
  }
}

// 记住密码选项变化
const handleRememberChange = (e) => {
  rememberPassword.value = e.detail.value.includes('remember')
  if (!rememberPassword.value) {
    deletePassword(username.value)
  }
}

onMounted(() => {
  loadUserList()
})

const handleLogin = async () => {
  if (!username.value.trim()) {
    uni.showToast({
      title: '请输入用户名',
      icon: 'none'
    })
    return
  }

  if (!password.value.trim()) {
    uni.showToast({
      title: '请输入密码',
      icon: 'none'
    })
    return
  }

  loading.value = true

  try {
    // 直接调用 userStore.login，与 register.vue 中的用法一致
    const result = await userStore.login(username.value, password.value, 'USER', rememberPassword.value)
    
    if (result.success) {
      uni.showToast({
        title: '登录成功',
        icon: 'success'
      })
      
      setTimeout(() => {
        uni.switchTab({
          url: '/pages/index/index'
        }).catch((err) => {
          console.error('跳转失败:', err)
          uni.reLaunch({
            url: '/pages/index/index'
          })
        })
      }, 1000)
    } else {
      uni.showToast({
        title: result.error || '登录失败',
        icon: 'none'
      })
    }
  } catch (error) {
    console.error('登录错误:', error)
    uni.showToast({
      title: '登录失败，请重试',
      icon: 'none'
    })
  } finally {
    loading.value = false
  }
}

const goToRegister = () => {
  uni.navigateTo({
    url: '/pages/register/register'
  })
}
</script>

<style lang="scss" scoped>
.login-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40rpx;
  position: relative;
}

.login-box {
  width: 100%;
  max-width: 600rpx;
  background-color: #ffffff;
  border-radius: 24rpx;
  padding: 60rpx 40rpx;
  box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.1);
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  
  &.collapsed {
    padding: 40rpx 40rpx 30rpx;
  }
}

.logo-section {
  text-align: center;
  margin-bottom: 60rpx;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  
  &.logo-small {
    margin-bottom: 30rpx;
  }
}

.logo-text {
  display: block;
  font-size: 64rpx;
  font-weight: bold;
  color: #2563EB;
  margin-bottom: 20rpx;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  
  &.logo-text-small {
    font-size: 48rpx;
    margin-bottom: 10rpx;
  }
}

.slogan {
  display: block;
  font-size: 28rpx;
  color: #999;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  opacity: 1;
}

.login-box.collapsed .slogan {
  opacity: 0;
  height: 0;
  margin: 0;
  overflow: hidden;
}

.selected-avatar {
  text-align: center;
  margin-bottom: 30rpx;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  
  &.avatar-small {
    margin-bottom: 20rpx;
  }
}

.avatar-img {
  width: 120rpx;
  height: 120rpx;
  border-radius: 60rpx;
  border: 4rpx solid #2563EB;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.avatar-small .avatar-img {
  width: 80rpx;
  height: 80rpx;
  border-radius: 40rpx;
  border-width: 2rpx;
}

.form {
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.input-group {
  margin-bottom: 30rpx;
  position: relative;
}

.username-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.input {
  width: 100%;
  height: 88rpx;
  background-color: #F5F5F5;
  border-radius: 12rpx;
  padding: 0 30rpx;
  font-size: 28rpx;
  box-sizing: border-box;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.form-collapsed .input {
  height: 70rpx;
  font-size: 26rpx;
  padding: 0 24rpx;
}

.dropdown-btn {
  position: absolute;
  right: 20rpx;
  top: 50%;
  transform: translateY(-50%);
  width: 50rpx;
  height: 50rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
}

.dropdown-icon {
  font-size: 32rpx;
  color: #999;
  line-height: 1;
  font-weight: bold;
}

.form-collapsed .dropdown-btn {
  width: 40rpx;
  height: 40rpx;
  right: 16rpx;
}

.form-collapsed .dropdown-icon {
  font-size: 24rpx;
}

.user-list {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  margin-top: 10rpx;
  background-color: #ffffff;
  border-radius: 12rpx;
  box-shadow: 0 4rpx 16rpx rgba(0, 0, 0, 0.1);
  z-index: 100;
  max-height: 400rpx;
  overflow-y: auto;
}

.user-item {
  display: flex;
  align-items: center;
  padding: 20rpx 24rpx;
  border-bottom: 1rpx solid #F5F5F5;
  transition: background-color 0.2s ease;
  
  &:last-child {
    border-bottom: none;
  }
  
  &:active {
    background-color: #F5F5F5;
  }
}

.user-avatar {
  width: 64rpx;
  height: 64rpx;
  border-radius: 32rpx;
  margin-right: 20rpx;
  flex-shrink: 0;
}

.user-name {
  font-size: 28rpx;
  color: #333;
  flex: 1;
}

.remember-password {
  margin-bottom: 30rpx;
  display: flex;
  align-items: center;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  opacity: 1;
  max-height: 100rpx;
  overflow: hidden;
}

.form-collapsed .remember-password {
  opacity: 0;
  max-height: 0;
  margin-bottom: 0;
}

.checkbox-label {
  display: flex;
  align-items: center;
}

.checkbox-text {
  font-size: 28rpx;
  color: #333;
  margin-left: 12rpx;
}

.btn-primary {
  width: 100%;
  height: 88rpx;
  background-color: #2563EB;
  color: #ffffff;
  border: none;
  border-radius: 16rpx;
  font-size: 32rpx;
  font-weight: bold;
  margin-top: 40rpx;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  
  &:active {
    background-color: #1D4ED8;
  }
}

.form-collapsed .btn-primary {
  height: 70rpx;
  font-size: 28rpx;
  margin-top: 30rpx;
  border-radius: 12rpx;
}

.footer {
  text-align: center;
  margin-top: 40rpx;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  opacity: 1;
  max-height: 100rpx;
  overflow: hidden;
}

.form-collapsed .footer {
  opacity: 0;
  max-height: 0;
  margin-top: 0;
}

.link {
  color: #2563EB;
  font-size: 26rpx;
}
</style>
