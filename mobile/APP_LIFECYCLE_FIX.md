# 手机端页面无法显示内容 - 生命周期修复

## 问题
手机端 app 只有底部栏，没有内容，也不能登录。

## 原因
UniApp 页面应该使用 UniApp 特有的页面生命周期钩子（`onLoad`、`onShow`、`onReady`），而不是 Vue 的 `onMounted`。

## 修复内容

### 1. 首页 (`pages/index/index.vue`)
- ✅ 添加 `onLoad`、`onShow`、`onReady` 导入
- ✅ 将 `onMounted` 改为 `onLoad` + `onReady` + `onShow`
- ✅ `onLoad`: 初始化页面数据
- ✅ `onReady`: 页面渲染完成后加载内容
- ✅ `onShow`: 页面显示时检查是否需要重新加载

### 2. 发现页 (`pages/explore/explore.vue`)
- ✅ 添加 `onLoad`、`onShow` 导入
- ✅ 将 `onMounted` 改为 `onLoad` + `onShow`
- ✅ `onLoad`: 初始化
- ✅ `onShow`: 加载热门内容和活跃作者

## UniApp 页面生命周期说明

### UniApp 页面生命周期
- `onLoad`: 页面加载时触发，接收页面参数
- `onShow`: 页面显示/切入前台时触发
- `onReady`: 页面初次渲染完成时触发
- `onHide`: 页面隐藏/切入后台时触发
- `onUnload`: 页面卸载时触发

### Vue 生命周期（在页面中不完全适用）
- `onMounted`: Vue 组件挂载完成，但在 UniApp 页面中可能不会触发
- `onBeforeMount`: Vue 组件挂载前

## 建议
在 UniApp 页面中：
- ✅ 使用 `onLoad` 进行初始化
- ✅ 使用 `onShow` 进行数据刷新
- ✅ 使用 `onReady` 进行 DOM 操作
- ❌ 不要依赖 `onMounted`

## 测试
修复后，手机端应该能够：
1. 正常显示页面内容
2. 正常加载数据
3. 正常进行登录操作

