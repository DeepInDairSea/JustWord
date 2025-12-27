# 故障排查指南

## 问题：crypto$2.getRandomValues is not a function

### 原因
Node.js 版本过低。Vite 5.x 需要 Node.js 18.0.0 或更高版本。

### 解决方案

#### 方案一：升级 Node.js（推荐）

1. **下载并安装 Node.js 18+**
   - 访问 https://nodejs.org/
   - 下载 LTS 版本（推荐 20.x）
   - 安装后重启终端

2. **验证版本**
   ```bash
   node --version  # 应该显示 v18.x.x 或更高
   ```

3. **重新安装依赖**
   ```bash
   cd frontend
   rm -rf node_modules package-lock.json
   npm install
   npm run dev
   ```

#### 方案二：降级 Vite（临时方案）

如果暂时无法升级 Node.js，可以降级到 Vite 4.x：

1. **修改 package.json**
   ```json
   "devDependencies": {
     "vite": "^4.5.2"
   }
   ```

2. **重新安装**
   ```bash
   cd frontend
   rm -rf node_modules package-lock.json
   npm install
   npm run dev
   ```

### 其他常见问题

#### 端口被占用
```bash
# Windows 查看端口占用
netstat -ano | findstr :3000

# 修改 vite.config.ts 中的端口
server: {
  port: 3001  // 改为其他端口
}
```

#### 依赖安装失败
```bash
# 清除缓存重新安装
npm cache clean --force
rm -rf node_modules package-lock.json
npm install
```

#### 构建失败
```bash
# 检查 TypeScript 错误
npm run build

# 如果类型错误，可以暂时跳过类型检查
# 修改 package.json 中的 build 脚本：
"build": "vite build"  # 移除 vue-tsc
```




















