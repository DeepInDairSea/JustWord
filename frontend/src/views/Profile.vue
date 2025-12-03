<template>
  <div class="profile-page" :style="{ backgroundImage: `url(${selectedBackground})` }">
    <el-container>
      <el-header class="header">
        <div class="header-content">
          <el-button @click="$router.back()" :icon="ArrowLeft">返回</el-button>
          <h2>个人信息</h2>
        </div>
      </el-header>
      
      <el-main class="main-content">
        <div class="page-container">
          <el-card class="profile-card">
            <el-form :model="form" :rules="rules" ref="formRef" label-width="80px">
              <el-form-item label="头像">
                <el-avatar :src="form.avatar" :size="100" />
              </el-form-item>
              
              <el-form-item label="用户名">
                <el-input :model-value="userStore.user?.username || ''" disabled />
              </el-form-item>
              
              <el-form-item label="昵称" prop="nickname">
                <el-input v-model="form.nickname" />
              </el-form-item>
              
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="form.email" />
              </el-form-item>
              
              <el-form-item label="简介" prop="bio">
                <el-input
                  v-model="form.bio"
                  type="textarea"
                  :rows="4"
                  placeholder="介绍一下自己..."
                />
              </el-form-item>
              
              <el-form-item>
                <el-button type="primary" :loading="loading" @click="handleSubmit">
                  保存
                </el-button>
                <el-button @click="resetForm">重置</el-button>
              </el-form-item>
            </el-form>
          </el-card>
        </div>
      </el-main>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { updateUser } from '@/api/user'

// 随机背景图片
const backgroundImages = [
  'https://d00.paixin.com/thumbs/1683844/23082334/staff_1024.jpg',
  'https://bpic.588ku.com/video_listen/588ku_pic/24/05/10/8e9c7670704dee84e3f4b80dd487b6f7_snapshot_t0.jpg'
]
const selectedBackground = ref(backgroundImages[Math.floor(Math.random() * backgroundImages.length)])

const userStore = useUserStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({
  nickname: '',
  email: '',
  bio: '',
  avatar: ''
})

const rules: FormRules = {
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ]
}

const loadUserInfo = () => {
  if (userStore.user) {
    form.nickname = userStore.user.nickname || ''
    form.email = userStore.user.email || ''
    form.bio = userStore.user.bio || ''
    form.avatar = userStore.user.avatar || ''
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await updateUser(form)
        await userStore.fetchUserInfo()
        ElMessage.success('保存成功')
      } catch (error: any) {
        ElMessage.error(error.message || '保存失败')
      } finally {
        loading.value = false
      }
    }
  })
}

const resetForm = () => {
  loadUserInfo()
}

onMounted(async () => {
  if (!userStore.user) {
    await userStore.fetchUserInfo()
  }
  loadUserInfo()
})
</script>

<style scoped lang="scss">
.profile-page {
  min-height: 100vh;
  background-size: cover;
  background-position: center;
  background-repeat: no-repeat;
  background-attachment: fixed;
  position: relative;
  
  /* 确保所有模块浮于背景之上 */
  &::before {
    content: '';
    position: fixed;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    z-index: 0;
    pointer-events: none;
  }
  
  > * {
    position: relative;
    z-index: 1;
  }
}

.header {
  background-color: #FFFFFF;
  border-bottom: 1px solid #E0E0E0;
  padding: 0;
  height: 64px;
  line-height: 64px;
  
  .header-content {
    max-width: 1200px;
    margin: 0 auto;
    padding: 0 20px;
    display: flex;
    align-items: center;
    gap: 20px;
    
    h2 {
      margin: 0;
      font-size: 20px;
      font-weight: 600;
      color: #212121;
    }
  }
}

.main-content {
  padding: 40px 0;
}

.page-container {
  max-width: 800px;
  margin: 0 auto;
  padding: 0 20px;
}

.profile-card {
  :deep(.el-form-item__label) {
    font-weight: 500;
  }
}
</style>



