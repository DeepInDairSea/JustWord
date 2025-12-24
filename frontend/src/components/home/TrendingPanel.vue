<template>
  <div class="card-dark trend-panel">
    <h3 class="panel-title">趋势</h3>
    <ul class="trend-list">
      <li v-for="t in trends" :key="t.id" class="trend-item">
        <div class="trend-info">
          <span class="trend-title">{{ t.title }}</span>
          <span class="trend-count">{{ formatCount(t.tweetCount) }}</span>
        </div>
      </li>
    </ul>
  </div>
</template>

<script setup lang="ts">
import type { Trend } from '@/api/trend'

const props = defineProps<{ trends: Trend[] }>()

const formatCount = (n:number) =>
  n > 1000 ? (n/1000).toFixed(1)+'K' : n
</script>

<style scoped lang="scss">
.trend-panel {
  padding: 16px;
  border: 1px solid var(--tw-border);
  border-radius: 12px;
}
.panel-title {
  margin: 0 0 12px;
  font-size: 18px;
  font-weight: 700;
}
.trend-list {
  list-style:none; margin:0; padding:0;
}
.trend-item {
  padding: 10px 0;
  display:flex;
  justify-content:space-between;
}
.trend-item+ .trend-item { border-top:1px solid var(--tw-border); }
.trend-title { color: var(--tw-text); }
.trend-count { color: var(--tw-text-secondary); font-size:13px; }
</style>

