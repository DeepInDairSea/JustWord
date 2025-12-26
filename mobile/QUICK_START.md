# 快速开始指南

## 1. 安装依赖

```bash
cd mobile
npm install
```

## 2. 配置 API 地址

编辑 `utils/request.js`，修改 `BASE_URL`：

```javascript
const BASE_URL = 'http://your-api-server.com/api'
```

## 3. 运行项目

### H5 开发
```bash
npm run dev:h5
```

### 微信小程序开发
```bash
npm run dev:mp-weixin
```
然后在微信开发者工具中导入项目，选择 `mobile/dist/dev/mp-weixin` 目录。

### App 开发
使用 HBuilderX 打开项目，选择运行 -> 运行到手机或模拟器

## 4. 打包发布

### H5 打包
```bash
npm run build:h5
```

### 微信小程序打包
```bash
npm run build:mp-weixin
```
然后在微信开发者工具中上传代码。

### App 打包
在 HBuilderX 中选择：发行 -> 原生 App-云打包

## 注意事项

1. **微信小程序**: 需要在微信公众平台配置服务器域名
2. **App**: 需要在 `manifest.json` 中配置应用信息
3. **图片资源**: 需要创建 `static` 目录并添加图标和图片资源

## 项目结构说明

- `pages/` - 页面文件
- `components/` - 组件文件
- `api/` - API 接口封装
- `stores/` - 状态管理
- `utils/` - 工具函数
- `styles/` - 全局样式

## 下一步

1. 创建 `static/tabbar/` 目录，添加底部导航栏图标
2. 创建 `static/default-avatar.png` 默认头像
3. 根据实际需求调整页面样式和功能


