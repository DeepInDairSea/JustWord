# UniApp 调试指南

## 1. 查看日志的方法

### H5 平台（浏览器）
1. **HBuilderX 控制台**
   - 在 HBuilderX 底部可以看到"控制台"标签
   - 运行项目后，所有 `console.log`、`console.error` 等日志会显示在这里

2. **浏览器开发者工具**
   - 按 `F12` 打开浏览器开发者工具
   - 切换到 "Console" 标签查看 JavaScript 日志
   - 切换到 "Network" 标签查看网络请求
   - 切换到 "Sources" 标签可以设置断点调试

3. **Vue DevTools**
   - 安装 Vue DevTools 浏览器扩展
   - 可以在浏览器中查看 Vue 组件状态、Pinia store 等

### 微信小程序平台
1. **微信开发者工具控制台**
   - 打开微信开发者工具
   - 底部有"控制台"标签，显示所有日志
   - 可以查看 `console.log`、网络请求、错误信息等

2. **真机调试**
   - 在微信开发者工具中点击"预览"或"真机调试"
   - 手机微信扫码后，可以在开发者工具中查看真机日志

### App 平台（Android/iOS）
1. **HBuilderX 控制台**
   - 运行到手机后，HBuilderX 控制台会显示日志
   - 需要开启"日志输出"选项

2. **Android Studio Logcat（Android）**
   - 连接 Android 手机
   - 打开 Android Studio
   - 使用 Logcat 查看日志：`adb logcat | grep uni`

3. **Xcode Console（iOS）**
   - 连接 iOS 设备
   - 打开 Xcode
   - 在 Console 中查看日志

## 2. 常见问题排查

### 问题：页面空白，没有内容显示

**排查步骤：**

1. **检查控制台是否有错误**
   ```javascript
   // 在 main.js 中添加
   console.log('App 启动')
   
   // 在 App.vue 中添加
   console.log('App Launch')
   
   // 在页面组件中添加
   console.log('页面加载')
   ```

2. **检查网络请求**
   - 打开浏览器开发者工具的 Network 标签
   - 查看 API 请求是否发送
   - 检查请求 URL 是否正确
   - 检查请求是否返回数据

3. **检查 API 配置**
   - 确认 `api/request.js` 中的 `baseURL` 是否正确
   - 确认后端服务是否运行
   - 检查跨域配置

4. **检查页面路由**
   - 确认 `pages.json` 中首页路径是否正确
   - 确认 `pages/index/index.vue` 文件是否存在

5. **检查数据加载**
   ```javascript
   // 在 loadContent 函数中添加日志
   console.log('开始加载内容')
   console.log('请求参数:', { page: page.value, pageSize: pageSize.value })
   console.log('响应数据:', response)
   ```

### 问题：API 请求失败

**排查步骤：**

1. **检查 baseURL**
   ```javascript
   // 在 utils/request.js 中
   console.log('API Base URL:', baseURL)
   ```

2. **检查请求拦截器**
   - 查看请求头是否正确添加
   - 检查 token 是否存在

3. **检查响应拦截器**
   - 查看错误处理逻辑
   - 检查状态码处理

4. **检查网络连接**
   - 确认后端服务是否运行
   - 使用 Postman 或 curl 测试 API

### 问题：页面样式异常

**排查步骤：**

1. **检查样式文件**
   - 确认 `styles/index.scss` 是否存在
   - 检查样式是否正确引入

2. **检查 rpx 单位**
   - UniApp 使用 rpx 作为响应式单位
   - 1rpx = 屏幕宽度 / 750

3. **检查组件样式**
   - 使用浏览器开发者工具检查元素样式
   - 查看是否有样式冲突

## 3. 调试技巧

### 添加调试日志

```javascript
// 在关键位置添加日志
console.log('=== 调试信息 ===')
console.log('变量值:', variable)
console.log('对象:', JSON.stringify(obj, null, 2))
console.log('数组长度:', array.length)
```

### 使用断点调试

1. **浏览器断点**
   - 在浏览器开发者工具的 Sources 标签中
   - 找到对应的 JS 文件
   - 点击行号设置断点

2. **Vue DevTools**
   - 安装 Vue DevTools 扩展
   - 可以在组件中查看数据流

### 网络请求调试

```javascript
// 在 request.js 中添加请求日志
console.log('请求:', {
  url: config.url,
  method: config.method,
  data: config.data,
  headers: config.headers
})

// 添加响应日志
console.log('响应:', {
  status: response.status,
  data: response.data
})
```

## 4. 快速调试命令

### 在代码中添加调试面板

```vue
<template>
  <view>
    <!-- 开发环境显示调试信息 -->
    <view v-if="isDev" class="debug-panel">
      <text>调试信息</text>
      <text>用户登录: {{ userStore.isLoggedIn }}</text>
      <text>内容数量: {{ contentList.length }}</text>
    </view>
    
    <!-- 正常内容 -->
    ...
  </view>
</template>

<script setup>
const isDev = process.env.NODE_ENV === 'development'
</script>
```

## 5. 常见错误及解决方案

### 错误：Cannot read property 'xxx' of undefined
- **原因**：对象未初始化
- **解决**：添加默认值或可选链操作符 `?.`

### 错误：Network request failed
- **原因**：网络请求失败
- **解决**：检查 baseURL、网络连接、后端服务

### 错误：Page not found
- **原因**：页面路径错误
- **解决**：检查 `pages.json` 配置

### 错误：Module not found
- **原因**：导入路径错误
- **解决**：检查文件路径，使用相对路径或别名

## 6. 性能调试

### 查看渲染性能
- 使用浏览器 Performance 标签
- 查看组件渲染时间
- 检查是否有不必要的重渲染

### 查看内存使用
- 使用浏览器 Memory 标签
- 检查是否有内存泄漏

## 7. 真机调试注意事项

1. **确保手机和电脑在同一网络**
2. **检查防火墙设置**
3. **Android 需要开启 USB 调试**
4. **iOS 需要信任开发者证书**

## 8. 获取帮助

如果遇到问题：
1. 查看 HBuilderX 控制台的错误信息
2. 查看浏览器/开发者工具的控制台
3. 检查网络请求的响应
4. 查看 UniApp 官方文档：https://uniapp.dcloud.net.cn/

