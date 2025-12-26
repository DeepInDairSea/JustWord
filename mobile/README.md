# 只言 - 移动端应用

基于 uniapp 开发的跨平台移动应用，支持 iOS、Android 和微信小程序。

## 技术栈

- **框架**: uniapp (Vue 3)
- **状态管理**: Pinia
- **UI 框架**: 原生组件 + 自定义样式
- **网络请求**: uni.request 封装

## 项目结构

```
mobile/
├── api/              # API 接口封装
├── components/       # 公共组件
├── pages/           # 页面
│   ├── index/       # 首页
│   ├── explore/     # 发现页
│   ├── create/      # 发布页
│   ├── messages/    # 消息页
│   ├── profile/     # 个人中心
│   ├── login/       # 登录页
│   └── register/    # 注册页
├── stores/          # 状态管理
├── styles/         # 全局样式
├── utils/          # 工具函数
├── App.vue         # 应用根组件
├── main.js         # 入口文件
├── manifest.json   # 应用配置
├── pages.json      # 页面路由配置
└── package.json    # 项目依赖
```

## 开发指南

### 环境要求

- Node.js >= 16.0.0
- HBuilderX 或 VS Code + uniapp 插件

### 安装依赖

```bash
cd mobile
npm install
```

### 开发运行

#### H5 开发
```bash
npm run dev:h5
```

#### 微信小程序开发
```bash
npm run dev:mp-weixin
```
然后在微信开发者工具中导入项目，选择 `mobile/dist/dev/mp-weixin` 目录。

#### App 开发
```bash
npm run dev:app
```
需要在 HBuilderX 中打开项目，使用真机运行或模拟器。

### 构建打包

#### H5 构建
```bash
npm run build:h5
```

#### 微信小程序构建
```bash
npm run build:mp-weixin
```

#### App 构建
在 HBuilderX 中选择：发行 -> 原生 App-云打包

## 配置说明

### API 地址配置

在 `utils/request.js` 中修改 `BASE_URL`:

```javascript
const BASE_URL = process.env.NODE_ENV === 'development' 
  ? 'http://localhost:8080/api'  // 开发环境
  : 'https://your-api-domain.com/api'  // 生产环境
```

### 微信小程序配置

1. 在 `manifest.json` 中配置 `mp-weixin.appid`
2. 在微信公众平台配置服务器域名

### App 配置

1. 在 `manifest.json` 中配置应用信息
2. 配置应用图标和启动页
3. 配置权限和模块

## 功能特性

### 已实现功能

- ✅ 用户登录/注册
- ✅ 内容流展示
- ✅ 点赞/收藏
- ✅ 关注/取消关注
- ✅ 私信聊天
- ✅ 用户主页
- ✅ 搜索功能

### 待实现功能

- ⏳ 评论功能
- ⏳ 图片上传
- ⏳ 视频播放
- ⏳ 推送通知
- ⏳ 消息缓存（IndexedDB）

## 平台差异处理

### 条件编译

uniapp 支持条件编译，可以在不同平台使用不同的代码：

```javascript
// #ifdef H5
// H5 平台特有代码
// #endif

// #ifdef MP-WEIXIN
// 微信小程序特有代码
// #endif

// #ifdef APP-PLUS
// App 平台特有代码
// #endif
```

### 样式适配

使用 `rpx` 单位进行响应式布局，uniapp 会自动转换为对应平台的像素单位。

## 注意事项

1. **网络请求**: 使用封装的 `request` 方法，不要直接使用 `uni.request`
2. **存储**: 使用 `uni.getStorageSync` 和 `uni.setStorageSync`，不要使用 `localStorage`
3. **路由**: 使用 `uni.navigateTo`、`uni.switchTab` 等，不要使用 `vue-router`
4. **组件**: 优先使用 uniapp 内置组件，如 `view`、`text`、`image` 等

## 常见问题

### 1. 微信小程序网络请求失败

检查是否在微信公众平台配置了服务器域名。

### 2. App 打包失败

检查 `manifest.json` 配置是否正确，特别是应用图标和启动页配置。

### 3. 样式不生效

检查是否使用了平台不支持的 CSS 属性，使用条件编译处理平台差异。

## 开发规范

1. **代码风格**: 遵循 Vue 3 组合式 API 规范
2. **命名规范**: 使用驼峰命名，组件使用 PascalCase
3. **注释**: 关键逻辑添加注释说明
4. **错误处理**: 所有异步操作都要有错误处理

## 更新日志

### v1.0.0 (2024-01-XX)
- 初始版本
- 实现基础功能

## 许可证

MIT License


