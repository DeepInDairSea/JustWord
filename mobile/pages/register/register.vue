<template>
  <view class="register-container">
    <view class="register-box">
      <view class="logo">
        <text class="logo-text">只言</text>
        <text class="slogan">随时记下灵感</text>
      </view>

      <view class="form">
        <view class="input-group">
          <input 
            class="input" 
            type="text" 
            placeholder="用户名" 
            v-model="username"
            maxlength="20"
          />
        </view>

        <view class="input-group">
          <input 
            class="input" 
            type="text" 
            placeholder="昵称（可选）" 
            v-model="nickname"
            maxlength="20"
          />
        </view>

        <view class="input-group">
          <input 
            class="input" 
            type="password" 
            placeholder="密码" 
            v-model="password"
            maxlength="20"
          />
        </view>

        <view class="input-group">
          <input 
            class="input" 
            type="password" 
            placeholder="确认密码" 
            v-model="confirmPassword"
            maxlength="20"
          />
        </view>

        <button class="btn-primary" @click="handleRegister" :loading="loading">
          {{ loading ? '注册中...' : '注册' }}
        </button>

        <view class="footer">
          <text class="link" @click="goToLogin">已有账号？立即登录</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { useUserStore } from '../../stores/user'

const userStore = useUserStore()

const username = ref('')
const nickname = ref('')
const password = ref('')
const confirmPassword = ref('')
const loading = ref(false)

const handleRegister = async () => {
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

  if (password.value !== confirmPassword.value) {
    uni.showToast({
      title: '两次密码不一致',
      icon: 'none'
    })
    return
  }

  loading.value = true

  try {
    const result = await userStore.register(
      username.value, 
      password.value, 
      nickname.value || undefined
    )
    
    if (result.success) {
      uni.showToast({
        title: '注册成功',
        icon: 'success'
      })
      
      setTimeout(() => {
        uni.navigateBack()
      }, 1000)
    } else {
      uni.showToast({
        title: result.error || '注册失败',
        icon: 'none'
      })
    }
  } catch (error) {
    console.error('注册错误:', error)
    uni.showToast({
      title: '注册失败，请重试',
      icon: 'none'
    })
  } finally {
    loading.value = false
  }
}

const goToLogin = () => {
  uni.navigateBack()
}
</script>

<style lang="scss" scoped>
.register-container {
  min-height: 100vh;
  background: linear-gradient(135deg, #2563EB 0%, #1D4ED8 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40rpx;
}

.register-box {
  width: 100%;
  max-width: 600rpx;
  background-color: #ffffff;
  border-radius: 24rpx;
  padding: 60rpx 40rpx;
  box-shadow: 0 8rpx 32rpx rgba(0, 0, 0, 0.1);
}

.logo {
  text-align: center;
  margin-bottom: 60rpx;
}

.logo-text {
  display: block;
  font-size: 64rpx;
  font-weight: bold;
  color: #2563EB;
  margin-bottom: 20rpx;
}

.slogan {
  display: block;
  font-size: 28rpx;
  color: #999;
}

.form {
  .input-group {
    margin-bottom: 30rpx;
  }

  .input {
    width: 100%;
    height: 88rpx;
    background-color: #F5F5F5;
    border-radius: 12rpx;
    padding: 0 30rpx;
    font-size: 28rpx;
    box-sizing: border-box;
  }

  .btn-primary {
    width: 100%;
    height: 88rpx;
    background-color: #2563EB;
    color: #ffffff;
    border: none;
    border-radius: 12rpx;
    font-size: 32rpx;
    font-weight: bold;
    margin-top: 40rpx;
    
    &:active {
      background-color: #1D4ED8;
    }
  }

  .footer {
    text-align: center;
    margin-top: 40rpx;
  }

  .link {
    color: #2563EB;
    font-size: 26rpx;
  }
}
</style>


