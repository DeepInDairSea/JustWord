# 项目设置指南

## 推荐方式：使用 HBuilderX

uniapp 项目推荐使用 HBuilderX 官方 IDE 进行开发，这样可以避免依赖安装问题。

### 步骤

1. **下载 HBuilderX**
   - 访问：https://www.dcloud.io/hbuilderx.html
   - 下载并安装 HBuilderX

2. **创建项目**
   - 打开 HBuilderX
   - 文件 -> 新建 -> 项目
   - 选择 "uni-app" -> "默认模板" 或 "Vue3/Vite版"
   - 项目名称：`justword-mobile`
   - 选择位置：`F:\JAVAReference\JAVA\JustWord\mobile`

3. **复制文件**
   - 将我们创建的所有页面、组件、工具文件复制到 HBuilderX 创建的项目中
   - 覆盖 `pages.json`、`manifest.json` 等配置文件

4. **运行项目**
   - 在 HBuilderX 中直接运行到浏览器/微信开发者工具/手机

## 如果使用 CLI 方式

### 方法一：使用官方 CLI

```bash
# 安装 uniapp CLI
npm install -g @dcloudio/uvm

# 创建项目
uvm create justword-mobile

# 进入项目
cd justword-mobile

# 安装依赖
npm install
```

### 方法二：修复当前项目

如果当前项目安装失败，尝试：

```bash
# 1. 删除 node_modules 和 lock 文件
rm -rf node_modules package-lock.json

# 2. 使用 npm 安装（允许 peer dependencies 警告）
npm install --legacy-peer-deps

# 或者使用 yarn
yarn install
```

### 方法三：最小化依赖

如果上述方法都不行，可以创建一个最小化的 package.json：

```json
{
  "name": "justword-mobile",
  "version": "1.0.0",
  "scripts": {
    "dev:h5": "uni",
    "dev:mp-weixin": "uni -p mp-weixin"
  },
  "dependencies": {
    "pinia": "^2.1.7",
    "vue": "^3.4.21"
  },
  "devDependencies": {
    "@dcloudio/vite-plugin-uni": "latest",
    "sass": "^1.69.5",
    "vite": "^5.0.8"
  }
}
```

然后运行：
```bash
npm install --legacy-peer-deps
```

## 验证安装

安装成功后，运行：

```bash
npm run dev:h5
```

如果看到编译成功并打开浏览器，说明安装成功。

## 常见问题

### Q: 提示找不到 @dcloudio/vite-plugin-uni
A: 尝试使用 `latest` 标签或指定具体版本号

### Q: 版本冲突
A: 使用 `--legacy-peer-deps` 参数安装

### Q: 想使用 HBuilderX
A: 这是最推荐的方式，可以避免所有依赖问题


