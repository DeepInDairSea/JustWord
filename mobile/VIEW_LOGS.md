# 查看 UniApp 日志的方法

## 方法 1：HBuilderX 控制台
1. 在 HBuilderX 底部找到"控制台"标签
2. 运行应用后，所有 `console.log` 会显示在这里

## 方法 2：使用 ADB 查看 Android 日志

### Windows PowerShell:
```powershell
# 查看所有日志
adb logcat

# 只查看 UniApp 相关日志
adb logcat | Select-String "console|uni|mobile"

# 清除旧日志后查看新日志
adb logcat -c
adb logcat | Select-String "console"
```

### 或者使用 grep（如果安装了）:
```bash
adb logcat | grep -i "console\|uni\|mobile"
```

## 方法 3：在代码中添加更明显的调试信息

如果控制台看不到日志，可以在页面上直接显示调试信息：

在 `pages/index/index.vue` 的 `<template>` 中添加：

```vue
<template>
  <view class="container">
    <!-- 调试信息（开发环境显示） -->
    <view v-if="showDebug" class="debug-panel">
      <text>调试模式</text>
      <text>内容数量: {{ contentList.length }}</text>
      <text>加载中: {{ loading }}</text>
      <text>API地址: {{ apiUrl }}</text>
    </view>
    
    <!-- 原有内容 -->
    ...
  </view>
</template>
```

## 方法 4：使用 uni.showModal 显示调试信息

在关键位置添加：

```javascript
uni.showModal({
  title: '调试信息',
  content: `内容数量: ${contentList.value.length}\n加载中: ${loading.value}`,
  showCancel: false
})
```

## 常见问题

### 问题：控制台没有任何日志
- 检查 HBuilderX 控制台是否打开
- 检查是否选择了正确的运行平台
- 尝试使用 ADB 查看日志

### 问题：看到错误日志
- 复制完整的错误信息
- 检查错误发生的具体位置
- 查看网络请求是否成功

