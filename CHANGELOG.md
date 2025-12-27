# 更新日志

## [1.0.0] - 2024-01-XX

### 新增功能

- ✨ 用户注册和登录功能
- ✨ JWT 无状态认证，支持 Token 刷新
- ✨ 用户资料管理（昵称、头像、邮箱、简介）
- ✨ 文字片段（只言）的创建、查询、更新、删除
- ✨ 内容分页查询和详情查看
- ✨ 浏览量统计（异步处理）
- ✨ API 网关统一路由和鉴权
- ✨ 基于 Redis 的限流保护
- ✨ 前端红白主题 UI 设计
- ✨ 响应式布局，支持桌面和平板设备

### 技术栈

- 后端：Java 17 + Spring Boot 3.2 + Spring Cloud 2023.x
- 前端：Vue 3 + TypeScript + Vite + Element Plus
- 微服务：Gateway、Auth、User、Content
- 中间件：Nacos、Redis、MySQL、RabbitMQ

### 架构特性

- 微服务架构，服务间通过 Nacos 服务发现
- 统一配置管理（Nacos Config）
- 统一响应格式和异常处理
- API 文档（Swagger/Knife4j）
- Docker 容器化部署




















