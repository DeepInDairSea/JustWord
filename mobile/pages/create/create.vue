<template>
  <view class="create-container">
    <!-- 未登录提示 -->
    <view v-if="!userStore.isLoggedIn" class="login-prompt">
      <text class="prompt-icon">🔐</text>
      <text class="prompt-text">登录后查看更多精彩内容</text>
      <button class="prompt-btn" @click="goToLogin">立即登录</button>
    </view>
    
    <view v-else class="form">
      <textarea 
        class="content-input" 
        v-model="content"
        placeholder="写点什么..."
        maxlength="500"
        :show-confirm-bar="false"
      />
      <view class="char-count">{{ content.length }}/500</view>

      <view class="image-list" v-if="images.length > 0">
        <view 
          v-for="(img, idx) in images" 
          :key="idx"
          class="image-item"
        >
          <image :src="img" mode="aspectFill" class="preview-image" />
          <view class="delete-btn" @click="removeImage(idx)">×</view>
        </view>
      </view>

      <view class="actions">
        <button class="btn-icon" @click="chooseImage">
          <text>📷</text>
        </button>
        <button class="btn-submit" @click="handleSubmit" :loading="submitting">
          {{ submitting ? '发布中...' : '发布' }}
        </button>
      </view>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { useUserStore } from '../../stores/user'
import { contentApi } from '../../api/request'
import { onLoad } from '@dcloudio/uni-app'
import { checkLoginAndIntercept } from '../../utils/authGuard'

const userStore = useUserStore()

const content = ref('')
const images = ref([])
const submitting = ref(false)

const chooseImage = () => {
  uni.chooseImage({
    count: 9 - images.value.length,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: (res) => {
      // 上传图片到服务器
      uploadImages(res.tempFilePaths)
    }
  })
}

const uploadImages = async (tempPaths) => {
  // TODO: 实现图片上传
  images.value = [...images.value, ...tempPaths]
}

const removeImage = (index) => {
  images.value.splice(index, 1)
}

const goToLogin = () => {
  uni.reLaunch({
    url: '/pages/login/login'
  })
}

const handleSubmit = async () => {
  // 检查登录状态并拦截
  const canProceed = await checkLoginAndIntercept('publish', () => {
    // 登录成功后的回调
    handleSubmit()
  })
  if (!canProceed) return

  if (!content.value.trim() && images.value.length === 0) {
    uni.showToast({
      title: '请输入内容或上传图片',
      icon: 'none'
    })
    return
  }

  submitting.value = true

  try {
    await contentApi.createContent({
      text: content.value,
      images: images.value,
      contentType: images.value.length > 0 ? 'image' : 'text'
    })

    uni.showToast({
      title: '发布成功',
      icon: 'success'
    })

    // 清空表单
    content.value = ''
    images.value = []

    // 返回首页
    setTimeout(() => {
      uni.switchTab({
        url: '/pages/index/index'
      })
    }, 1000)
  } catch (error) {
    console.error('发布失败:', error)
    uni.showToast({
      title: error.message || '发布失败',
      icon: 'none'
    })
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.create-container {
  min-height: 100vh;
  background-color: #F8F8F8;
  padding: 20rpx;
}

.form {
  background-color: #ffffff;
  border-radius: 16rpx;
  padding: 30rpx;
}

.content-input {
  width: 100%;
  min-height: 400rpx;
  font-size: 30rpx;
  line-height: 1.6;
  margin-bottom: 20rpx;
}

.char-count {
  text-align: right;
  font-size: 24rpx;
  color: #999;
  margin-bottom: 20rpx;
}

.image-list {
  display: flex;
  flex-wrap: wrap;
  gap: 20rpx;
  margin-bottom: 30rpx;
}

.image-item {
  position: relative;
  width: 200rpx;
  height: 200rpx;
}

.preview-image {
  width: 100%;
  height: 100%;
  border-radius: 8rpx;
}

.delete-btn {
  position: absolute;
  top: -10rpx;
  right: -10rpx;
  width: 40rpx;
  height: 40rpx;
  background-color: #FF6B6B;
  color: #ffffff;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 32rpx;
}

.actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.btn-icon {
  width: 80rpx;
  height: 80rpx;
  background-color: #F5F5F5;
  border: none;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 40rpx;
}

.btn-submit {
  flex: 1;
  margin-left: 20rpx;
  height: 80rpx;
  background-color: #2563EB;
  color: #ffffff;
  border: none;
  border-radius: 40rpx;
  font-size: 32rpx;
  font-weight: bold;
}
</style>


