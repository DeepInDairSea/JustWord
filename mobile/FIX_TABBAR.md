# TabBar 图标问题修复

## 问题
tabBar 配置中引用了多个图标文件，但这些文件不存在，可能导致页面无法正常加载。

## 解决方案

### 方案 1：创建占位图标（推荐）
在 `mobile/static/tabbar/` 目录下创建以下图标文件：
- `home.png` 和 `home-active.png` (首页)
- `explore.png` 和 `explore-active.png` (发现)
- `create.png` 和 `create-active.png` (发布)
- `messages.png` 和 `messages-active.png` (消息)
- `profile.png` 和 `profile-active.png` (我的)

图标尺寸建议：81x81px (2倍图) 或 162x162px (3倍图)

### 方案 2：暂时移除图标（快速测试）
修改 `pages.json`，移除 `iconPath` 和 `selectedIconPath`，只保留文本标签。

### 方案 3：使用在线图标
可以使用 uni-app 的图标库或在线图标服务。

## 快速修复命令

如果需要快速测试，可以暂时注释掉 tabBar 配置中的图标路径。

