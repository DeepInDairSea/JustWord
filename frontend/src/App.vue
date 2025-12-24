<template>
  <LeftNav />
  <div class="main-wrapper">
  <router-view />
  </div>
</template>

<script setup lang="ts">
import LeftNav from '@/components/LeftNav.vue'
</script>

<style scoped lang="scss">
.main-wrapper {
  margin-left: 240px; /* 左侧导航宽度 */
  min-height: 100vh;
}
</style>








