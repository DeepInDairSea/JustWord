# 导航系统使用指南

## 概述

移动端应用统一了多种导航操控方式，包括：
- **状态栏**：系统状态栏样式控制
- **导航栏**：页面顶部导航栏（标题、返回按钮等）
- **底部栏**：TabBar 底部导航栏
- **侧边栏**：侧滑菜单栏
- **返回按钮**：统一的返回处理逻辑

## 组件说明

### 1. NavigationBar（导航栏组件）

自定义导航栏组件，支持：
- 自定义标题
- 返回按钮（可配置显示/隐藏）
- 右侧操作区域（插槽）

**使用示例：**

```vue
<template>
  <view>
    <NavigationBar 
      title="页面标题" 
      :show-back="true"
      @back="handleBack"
    >
      <template #right>
        <text>操作</text>
      </template>
    </NavigationBar>
    
    <!-- 页面内容，需要添加 padding-top 避免被导航栏遮挡 -->
    <view class="content" :style="{ paddingTop: '88rpx' }">
      <!-- 内容 -->
    </view>
  </view>
</template>

<script setup>
import NavigationBar from '@/components/common/NavigationBar.vue'

const handleBack = () => {
  console.log('返回')
}
</script>
```

### 2. TabBar（底部栏组件）

底部 TabBar 组件，支持：
- 5个主要标签页
- 当前页面高亮
- 安全区域适配

**使用示例：**

```vue
<template>
  <view>
    <!-- 页面内容，需要添加 padding-bottom 避免被底部栏遮挡 -->
    <view class="content" :style="{ paddingBottom: '120rpx' }">
      <!-- 内容 -->
    </view>
    
    <TabBar @change="handleTabChange" />
  </view>
</template>

<script setup>
import TabBar from '@/components/common/TabBar.vue'

const handleTabChange = (item) => {
  console.log('切换到:', item)
}
</script>
```

### 3. SideBar（侧边栏组件）

侧滑菜单栏组件，支持：
- 用户信息展示
- 菜单列表
- 自动适配登录状态

**使用示例：**

```vue
<template>
  <view>
    <!-- 触发按钮 -->
    <view @click="showSidebar = true">打开菜单</view>
    
    <SideBar 
      v-model:visible="showSidebar"
      @close="handleSidebarClose"
    />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import SideBar from '@/components/common/SideBar.vue'

const showSidebar = ref(false)

const handleSidebarClose = () => {
  console.log('侧边栏关闭')
}
</script>
```

## 工具函数

### navigation.js

提供统一的导航工具函数：

#### setStatusBarStyle(options)

设置状态栏样式

```javascript
import { setStatusBarStyle } from '@/utils/navigation'

setStatusBarStyle({
  style: 'dark', // 'light' | 'dark'
  backgroundColor: '#ffffff',
  title: '页面标题'
})
```

#### handlePageBack(options)

统一页面返回处理

```javascript
import { handlePageBack } from '@/utils/navigation'

handlePageBack({
  delta: 1, // 返回层数
  fallbackUrl: '/pages/index/index' // 无法返回时的备用页面
})
```

#### navigateTo(url, options)

统一页面跳转

```javascript
import { navigateTo } from '@/utils/navigation'

// 普通页面跳转
navigateTo('/pages/detail/detail', {
  params: { id: 123 }
})

// TabBar 页面跳转
navigateTo('/pages/index/index', {
  type: 'switchTab'
})
```

#### getSafeAreaInsets()

获取安全区域信息

```javascript
import { getSafeAreaInsets } from '@/utils/navigation'

const insets = getSafeAreaInsets()
console.log('顶部安全区域:', insets.top)
console.log('底部安全区域:', insets.bottom)
```

## 页面配置

### pages.json 配置

所有页面的导航栏配置统一在 `pages.json` 中：

```json
{
  "path": "pages/example/example",
  "style": {
    "navigationBarTitleText": "页面标题",
    "navigationBarBackgroundColor": "#ffffff",
    "navigationBarTextStyle": "black",
    "enablePullDownRefresh": true,
    "navigationStyle": "custom" // 使用自定义导航栏时设置为 "custom"
  }
}
```

### manifest.json 配置

全局导航栏配置：

```json
{
  "globalStyle": {
    "navigationBarTextStyle": "black",
    "navigationBarTitleText": "只言",
    "navigationBarBackgroundColor": "#ffffff",
    "backgroundColor": "#F8F8F8"
  }
}
```

## 最佳实践

### 1. 使用自定义导航栏

对于需要自定义样式的页面（如聊天页面），使用 `NavigationBar` 组件：

```vue
<template>
  <view>
    <NavigationBar title="私信" :show-back="true" />
    <!-- 内容 -->
  </view>
</template>
```

在 `pages.json` 中设置：

```json
{
  "navigationStyle": "custom"
}
```

### 2. 使用系统导航栏

对于普通页面，使用系统导航栏：

```json
{
  "navigationBarTitleText": "页面标题",
  "navigationBarBackgroundColor": "#ffffff"
}
```

### 3. 统一返回处理

所有页面使用统一的返回处理：

```javascript
import { handlePageBack } from '@/utils/navigation'

const goBack = () => {
  handlePageBack({
    fallbackUrl: '/pages/index/index'
  })
}
```

### 4. 适配安全区域

所有固定定位的元素需要适配安全区域：

```vue
<template>
  <view class="fixed-bottom" :style="{ paddingBottom: safeAreaBottom + 'px' }">
    <!-- 内容 -->
  </view>
</template>

<script setup>
import { getSafeAreaInsets } from '@/utils/navigation'

const { bottom: safeAreaBottom } = getSafeAreaInsets()
</script>
```

## 注意事项

1. **自定义导航栏**：使用自定义导航栏时，需要在 `pages.json` 中设置 `"navigationStyle": "custom"`
2. **安全区域**：底部固定元素需要适配安全区域（iPhone X 等设备）
3. **状态栏高度**：自定义导航栏需要添加状态栏高度的 padding-top
4. **TabBar 页面**：TabBar 页面必须使用 `uni.switchTab` 跳转
5. **返回处理**：统一使用 `handlePageBack` 处理返回逻辑，避免无法返回的情况

## 组件位置

- `components/common/NavigationBar.vue` - 导航栏组件
- `components/common/TabBar.vue` - 底部栏组件
- `components/common/SideBar.vue` - 侧边栏组件
- `utils/navigation.js` - 导航工具函数








