<template>
  <div class="hot-panel">
    <div class="hot-header">
      <h3>热门只言</h3>
      <p>关注最近热度最高的分享</p>
    </div>
    <template v-if="hotContents.length">
      <ul class="hot-list">
        <li v-for="hot in hotContents" :key="hot.id" class="hot-item">
          <el-avatar :src="hot.avatar" :size="48" />
          <div class="hot-info">
            <div class="nickname-row">
              <span class="nickname">
                {{ (hot.userId && globalUserBatchLoader.getUser(hot.userId)?.nickname) || hot.nickname }}
              </span>
              <FollowBadge
                v-if="hot.userId && userStore.user?.id !== hot.userId"
                :user-id="hot.userId"
                :profile="hot.userId ? globalUserBatchLoader.getUser(hot.userId) : null"
              />
            </div>
            <div class="snippet">{{ getSnippet(hot.text) }}</div>
          </div>
          <span class="hot-score">
            🔥 {{ hot.likeCount ?? 0 }}
          </span>
        </li>
      </ul>
    </template>
    <el-empty v-else description="暂无热门内容" />
  </div>

  <div class="active-authors-panel side-card">
    <div class="panel-header">
      <h3>活跃作者榜</h3>
      <p>最近活跃与互动较高的作者</p>
    </div>
    <template v-if="activeAuthors.length">
      <ul class="author-list">
        <li v-for="(a, i) in activeAuthors" :key="a.nickname + i" class="author-item">
          <el-avatar :src="a.avatar" :size="40" />
          <div class="author-info">
            <div class="nickname-row">
              <span class="nickname">
                {{ (a.userId && globalUserBatchLoader.getUser(a.userId)?.nickname) || a.nickname || '匿名' }}
              </span>
              <FollowBadge
                v-if="a.userId && userStore.user?.id !== a.userId"
                :user-id="a.userId"
                :profile="a.userId ? globalUserBatchLoader.getUser(a.userId) : null"
              />
            </div>
            <div class="meta">近贴 {{ a.count }} · 获赞 {{ a.likes }}</div>
          </div>
          <span class="rank">#{{ i + 1 }}</span>
        </li>
      </ul>
    </template>
    <el-empty v-else description="暂无数据" />
  </div>
</template>

<script setup lang="ts">
import type { Content } from '@/types/content'
import { useUserStore } from '@/stores/user'
import FollowBadge from '@/components/common/FollowBadge.vue'
import { globalUserBatchLoader } from '@/composables/useUserBatchLoader'
import { onMounted } from 'vue'

const HOT_SNIPPET_LENGTH = 48

const props = defineProps<{
  hotContents: Content[]
  activeAuthors: Array<{ userId?: number; avatar?: string; nickname: string; count: number; likes: number }>
}>()

const userStore = useUserStore()

// 收集所有需要查询的用户 ID，添加到批量查询队列
onMounted(() => {
  const userIds: number[] = []
  props.hotContents.forEach((c: any) => {
    if (c.userId) userIds.push(c.userId)
  })
  props.activeAuthors.forEach((a) => {
    if (a.userId) userIds.push(a.userId)
  })
  if (userIds.length > 0) {
    globalUserBatchLoader.addUsers(userIds)
  }
})

const getSnippet = (text: string) => {
  if (!text) return ''
  if (text.length <= HOT_SNIPPET_LENGTH) return text
  return `${text.slice(0, HOT_SNIPPET_LENGTH)}...`
}
</script>

<style scoped lang="scss">
.hot-panel {
  width: 100%;
  box-sizing: border-box;
  background: #fff;
  padding: 20px;
  border-radius: 16px;
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.1);
  min-height: 360px;

  .hot-header {
    margin-bottom: 18px;

    h3 {
      margin: 0;
      font-size: 18px;
      color: #D32F2F;
    }

    p {
      margin: 4px 0 0;
      font-size: 13px;
      color: #9E9E9E;
    }
  }

  .hot-list {
    list-style: none;
    padding: 0;
    margin: 0;
    display: flex;
    flex-direction: column;
    gap: 16px;
  }

  .hot-item {
    display: flex;
    align-items: center;
    gap: 12px;
    padding: 12px;
    border-radius: 12px;
    background-color: #FFF5F5;

    .hot-info {
      flex: 1;

      .nickname {
        font-weight: 500;
        color: #B71C1C;
        margin-bottom: 4px;
      }

      .snippet {
        font-size: 13px;
        color: #424242;
        line-height: 1.4;
      }
    }

    .hot-score {
      font-size: 13px;
      color: #D32F2F;
      white-space: nowrap;
    }
  }
}

.side-card {
  width: 100%;
  box-sizing: border-box;
  background: #fff;
  padding: 20px;
  border-radius: 16px;
  box-shadow: 0 12px 30px rgba(0, 0, 0, 0.1);
  margin-top: 16px;
}

.active-authors-panel {
  /* 固定高度到只言大厅展开时的下沿 */
  /* 计算：只言大厅648px - 热门只言面板(约360px + padding 40px + header约50px) - 间距16px ≈ 182px */
  /* 但考虑到热门只言面板内容可能更多，使用更大的高度值 */
  min-height: 272px;
  height: 272px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.active-authors-panel .panel-header h3 {
  margin: 0 0 8px 0;
  font-size: 18px;
  color: #D32F2F;
}
.active-authors-panel .panel-header p {
  margin: 0 0 12px 0;
  font-size: 13px;
  color: #9E9E9E;
}
.active-authors-panel .author-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
  overflow-y: auto;
  /* 隐藏滚动条但保持滚动功能 */
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* IE 和 Edge */
  
  &::-webkit-scrollbar {
    display: none; /* Chrome, Safari, Opera */
  }
}
.active-authors-panel .author-item {
  display: flex;
  align-items: center;
  gap: 10px;
}
.active-authors-panel .author-info {
  flex: 1;
}
.active-authors-panel .author-info .nickname {
  font-weight: 500;
  color: #212121;
}
.active-authors-panel .author-info .meta {
  font-size: 12px;
  color: #9E9E9E;
  margin-top: 2px;
}
.active-authors-panel .rank {
  font-size: 12px;
  color: #D32F2F;
}
</style>