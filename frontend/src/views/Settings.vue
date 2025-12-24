<template>
  <div class="settings-page">
    <div class="page-header">
      <h2>设置</h2>
    </div>
    
    <el-card class="settings-card card-dark">
      <h3>账户设置</h3>
      <el-form label-width="100px">
        <el-form-item label="用户名">
          <el-input :value="userStore.user?.username" disabled />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="nickname" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="saveSettings">保存设置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <el-card class="settings-card card-dark">
      <h3>主题设置</h3>
      <el-form label-width="100px">
        <el-form-item label="主题模式">
          <el-switch
            v-model="themeStore.isDark"
            active-text="暗黑"
            inactive-text="明亮"
            @change="handleThemeChange"
          />
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { useThemeStore } from '@/stores/theme'

const userStore = useUserStore()
const themeStore = useThemeStore()
const nickname = ref(userStore.user?.nickname || '')

const saveSettings = () => {
  // TODO: 调用更新用户信息接口
  ElMessage.success('设置已保存')
}

const handleThemeChange = (val: boolean) => {
  themeStore.setTheme(val)
  ElMessage.info(val ? '已切换到暗黑模式' : '已切换到明亮模式')
}
</script>

<style scoped lang="scss">
.settings-page {
  max-width: 800px;
  margin: 0 auto;
  padding: 24px 16px;
  background: var(--tw-bg);
  min-height: 100vh;
}

.page-header {
  margin-bottom: 24px;
  
  h2 {
    font-size: 24px;
    font-weight: 700;
    color: var(--tw-text);
  }
}

.settings-card {
  border: 1px solid var(--tw-border);
  border-radius: 12px;
  padding: 24px;
  margin-bottom: 16px;
  
  h3 {
    margin: 0 0 20px;
    font-size: 18px;
    font-weight: 600;
    color: var(--tw-text);
  }
}
</style>
