# 安装问题修复指南

## 问题描述

如果遇到 `@dcloudio/uni-app@^3.0.0` 版本不存在的错误，这是因为 uniapp 的依赖配置已更新。

## 解决方案

### 方案一：使用 HBuilderX 创建项目（推荐）

1. 下载并安装 [HBuilderX](https://www.dcloud.io/hbuilderx.html)
2. 在 HBuilderX 中创建新的 uniapp 项目
3. 选择 Vue 3 模板
4. 将创建的项目文件复制到 `mobile` 目录
5. 然后安装依赖：
```bash
npm install
```

### 方案二：使用正确的依赖版本

如果使用 CLI 方式，请使用以下命令创建项目：

```bash
# 使用 @dcloudio/uvm 创建项目
npx @dcloudio/uvm

# 或者使用 HBuilderX CLI
npm install -g @dcloudio/uvm
uvm create justword-mobile
```

### 方案三：手动修复 package.json

如果已经创建了项目，可以尝试：

1. 删除 `node_modules` 和 `package-lock.json`
2. 使用更新后的 `package.json`（已修复）
3. 重新安装：
```bash
npm install
```

如果仍然失败，可以尝试：

```bash
npm install --legacy-peer-deps
```

## 验证安装

安装成功后，运行：

```bash
npm run dev:h5
```

如果能看到 H5 页面，说明安装成功。

## 注意事项

- uniapp 项目推荐使用 HBuilderX 进行开发
- 如果使用 VS Code，需要安装 uniapp 相关插件
- 确保 Node.js 版本 >= 16.0.0


