<template>
  <div class="create-page" :style="{ backgroundImage: `url(${selectedBackground})` }">
    <el-container>
      <el-header class="header">
        <div class="header-content">
          <el-button @click="$router.back()" :icon="ArrowLeft">返回</el-button>
          <h2>创作只言</h2>
        </div>
      </el-header>
      
      <el-main class="main-content">
        <div class="page-container">
          <el-card class="create-card">
            <el-form :model="form" :rules="rules" ref="formRef">
              <el-form-item prop="text">
                <el-input
                  v-model="form.text"
                  type="textarea"
                  :rows="10"
                  placeholder="在这里写下你的只言片语..."
                  maxlength="1000"
                  show-word-limit
                  class="text-input"
                />
              </el-form-item>
              
              <el-form-item>
                <div class="action-buttons">
                  <el-button
                    class="publish-btn"
                    size="large"
                    :loading="loading"
                    @click="handleSubmit"
                  >
                    发布
                  </el-button>
                  <el-button
                    class="floating-btn"
                    size="large"
                    @click="openFloatingInput"
                  >
                    开启浮动输入框
                  </el-button>
                  <el-button size="large" @click="$router.back()">取消</el-button>
                </div>
              </el-form-item>
            </el-form>
          </el-card>
        </div>
      </el-main>
    </el-container>
    <teleport to="body">
      <transition name="fade">
        <div v-if="floatingVisible" class="floating-overlay">
          <div class="floating-panel">
            <div class="floating-header">
              <h3>浮动输入框</h3>
            </div>
            <el-input
              v-model="floatingText"
              type="textarea"
              class="floating-input"
              :autosize="{ minRows: 6 }"
              maxlength="1000"
              show-word-limit
              placeholder="在这里尽情书写..."
            />
            <div class="floating-actions">
              <el-button
                class="publish-btn"
                size="large"
                :loading="loading"
                @click="handleFloatingPublish"
              >
                发布
              </el-button>
              <el-button class="exit-btn" size="large" @click="exitFloatingInput">
                退出浮动输入框
              </el-button>
            </div>
          </div>
        </div>
      </transition>
    </teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { createContent } from '@/api/content'

// 随机背景图片
const backgroundImages = [
  'https://d00.paixin.com/thumbs/1683844/23082334/staff_1024.jpg',
  'https://bpic.588ku.com/video_listen/588ku_pic/24/05/10/8e9c7670704dee84e3f4b80dd487b6f7_snapshot_t0.jpg'
]
const selectedBackground = ref(backgroundImages[Math.floor(Math.random() * backgroundImages.length)])

const router = useRouter()
const formRef = ref<FormInstance>()
const loading = ref(false)
const floatingVisible = ref(false)
const floatingText = ref('')

const form = reactive({
  text: ''
})

const rules: FormRules = {
  text: [
    { required: true, message: '请输入内容', trigger: 'blur' },
    { min: 1, max: 1000, message: '内容长度为1-1000个字符', trigger: 'blur' }
  ]
}

const openFloatingInput = () => {
  floatingText.value = form.text
  floatingVisible.value = true
}

const exitFloatingInput = () => {
  form.text = floatingText.value
  floatingVisible.value = false
}

const redirectHome = async (refresh = false) => {
  await router.push('/')
  if (refresh) {
    window.location.reload()
  }
}

const handleSubmit = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      loading.value = true
      try {
        await createContent(form.text)
        ElMessage.success('发布成功')
        floatingVisible.value = false
        await redirectHome(true)
      } catch (error: any) {
        ElMessage.error(error.message || '发布失败')
      } finally {
        loading.value = false
      }
    }
  })
}

const handleFloatingPublish = async () => {
  form.text = floatingText.value
  await handleSubmit()
}
</script>

<style scoped lang="scss">
.create-page {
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

.action-buttons {
  display: flex;
  gap: 12px;
}

.publish-btn {
  background-color: #D32F2F;
  border-color: #D32F2F;
  color: #fff;

  &:hover,
  &:focus {
    background-color: #B71C1C;
    border-color: #B71C1C;
    color: #fff;
  }
}

.floating-btn {
  color: #D32F2F;
  border-color: #D32F2F;

  &:hover,
  &:focus {
    color: #fff;
    background-color: #D32F2F;
    border-color: #D32F2F;
  }
}

.floating-overlay {
  position: fixed;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: rgba(0, 0, 0, 0.4);
  z-index: 2000;
}

.floating-panel {
  width: min(720px, 90vw);
  background-color: #fff;
  border-radius: 16px;
  padding: 24px;
  border: 3px solid #D32F2F;
  box-shadow: 0 12px 32px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
}

.floating-header {
  margin-bottom: 12px;

  h3 {
    margin: 0;
    color: #D32F2F;
  }
}

.floating-input {
  flex: 1;
  :deep(.el-textarea__inner) {
    font-size: 16px;
    line-height: 1.8;
    border: none;
    box-shadow: none;
  }
}

.floating-actions {
  margin-top: 16px;
  display: flex;
  gap: 12px;
  justify-content: flex-end;
}

.exit-btn {
  color: #D32F2F;
  border-color: #D32F2F;
  background-color: #fff;

  &:hover,
  &:focus {
    color: #fff;
    background-color: #D32F2F;
    border-color: #D32F2F;
  }
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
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

.create-card {
  .text-input {
    :deep(.el-textarea__inner) {
      font-size: 16px;
      line-height: 1.8;
      border: none;
      box-shadow: none;
      padding: 20px;
      
      &:focus {
        box-shadow: none;
      }
    }
  }
}
</style>




















