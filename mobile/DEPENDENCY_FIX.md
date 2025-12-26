# 依赖问题修复说明

## 问题

编译时出现错误：`Cannot find module '../../../uni-cli-shared/dist'`

## 原因

`@dcloudio/vite-plugin-uni` 需要 `@dcloudio/uni-cli-shared` 作为依赖，但 package.json 中缺少这个包。

## 解决方案

已修复 `package.json`，添加了缺失的依赖：

```json
"devDependencies": {
  "@dcloudio/types": "^3.4.8",
  "@dcloudio/uni-cli-shared": "latest",  // 已添加
  "@dcloudio/vite-plugin-uni": "latest",
  "sass": "^1.69.5",
  "vite": "^5.0.8"
}
```

## 安装命令

如果还有问题，可以手动安装：

```bash
cd mobile
npm install @dcloudio/uni-cli-shared --save-dev --legacy-peer-deps
```

## 验证

安装完成后，重新运行项目：

```bash
npm run dev:h5
```

应该可以正常编译了。

## 如果还有问题

如果仍然遇到依赖问题，建议：

1. **删除 node_modules 和 package-lock.json**
```bash
rm -rf node_modules package-lock.json
```

2. **重新安装所有依赖**
```bash
npm install --legacy-peer-deps
```

3. **或者使用 HBuilderX**
   - HBuilderX 会自动管理依赖，避免这些问题
   - 推荐使用 HBuilderX 进行开发


