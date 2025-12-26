# PowerShell 常用命令参考

## 删除文件和目录

### 删除 node_modules 目录
```powershell
Remove-Item -Recurse -Force node_modules
```

### 删除 package-lock.json 文件
```powershell
Remove-Item -Force package-lock.json
```

### 同时删除多个
```powershell
Remove-Item -Recurse -Force node_modules -ErrorAction SilentlyContinue
Remove-Item -Force package-lock.json -ErrorAction SilentlyContinue
```

## 安装依赖

### 普通安装
```powershell
npm install
```

### 使用 legacy-peer-deps（解决依赖冲突）
```powershell
npm install --legacy-peer-deps
```

### 安装特定包
```powershell
npm install 包名 --save-dev --legacy-peer-deps
```

## 运行项目

### H5 开发
```powershell
npm run dev:h5
```

### 微信小程序开发
```powershell
npm run dev:mp-weixin
```

## 清理并重新安装

```powershell
# 1. 删除 node_modules 和 lock 文件
Remove-Item -Recurse -Force node_modules -ErrorAction SilentlyContinue
Remove-Item -Force package-lock.json -ErrorAction SilentlyContinue

# 2. 重新安装
npm install --legacy-peer-deps
```

## 注意事项

- PowerShell 不支持 `rm -rf` 命令（这是 Linux/Unix 命令）
- 使用 `Remove-Item -Recurse -Force` 代替 `rm -rf`
- `-ErrorAction SilentlyContinue` 可以忽略文件不存在的错误

