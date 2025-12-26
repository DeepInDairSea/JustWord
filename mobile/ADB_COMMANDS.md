# ADB 命令参考

## ADB 路径
```
C:/Users/Administrator/AppData/Local/Android/Sdk/platform-tools/adb.exe
```

## PowerShell 命令

### 重启 ADB 服务器
```powershell
# 停止 ADB 服务器
& "C:/Users/Administrator/AppData/Local/Android/Sdk/platform-tools/adb.exe" kill-server

# 启动 ADB 服务器
& "C:/Users/Administrator/AppData/Local/Android/Sdk/platform-tools/adb.exe" start-server
```

### 查看连接的设备
```powershell
& "C:/Users/Administrator/AppData/Local/Android/Sdk/platform-tools/adb.exe" devices
```

### 查看日志
```powershell
& "C:/Users/Administrator/AppData/Local/Android/Sdk/platform-tools/adb.exe" logcat
```

### 清除日志
```powershell
& "C:/Users/Administrator/AppData/Local/Android/Sdk/platform-tools/adb.exe" logcat -c
```

## 添加到 PATH（可选）

如果你想直接使用 `adb` 命令，可以将以下路径添加到系统 PATH：
```
C:\Users\Administrator\AppData\Local\Android\Sdk\platform-tools
```

## 快速修复手机端白屏

1. **重启 ADB**（使用上面的命令）
2. **在 HBuilderX 中完全停止当前运行**
3. **重新运行到手机**

