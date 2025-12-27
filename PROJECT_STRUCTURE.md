# 项目结构说明

## 目录结构

```
JustWord/
├── justword-common/              # 公共模块
│   ├── src/main/java/com/justword/common/
│   │   ├── dto/                  # 数据传输对象
│   │   │   ├── ContentDTO.java
│   │   │   └── UserDTO.java
│   │   ├── exception/            # 异常处理
│   │   │   ├── BusinessException.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── result/               # 统一响应
│   │   │   ├── Result.java
│   │   │   └── ResultCode.java
│   │   └── util/                 # 工具类
│   │       └── JwtUtil.java
│   └── pom.xml
│
├── justword-gateway/             # API 网关
│   ├── src/main/java/com/justword/gateway/
│   │   ├── filter/               # 过滤器
│   │   │   ├── AuthGlobalFilter.java    # JWT 鉴权
│   │   │   └── RateLimitFilter.java     # 限流
│   │   └── GatewayApplication.java
│   ├── src/main/resources/
│   │   └── application.yml
│   ├── Dockerfile
│   └── pom.xml
│
├── justword-auth/                # 认证服务
│   ├── src/main/java/com/justword/auth/
│   │   ├── config/
│   │   │   └── SecurityConfig.java
│   │   ├── controller/
│   │   │   └── AuthController.java
│   │   ├── entity/
│   │   │   └── User.java
│   │   ├── mapper/
│   │   │   └── UserMapper.java
│   │   ├── service/
│   │   │   └── AuthService.java
│   │   └── AuthApplication.java
│   ├── src/main/resources/
│   │   └── application.yml
│   ├── Dockerfile
│   └── pom.xml
│
├── justword-user/               # 用户服务
│   ├── src/main/java/com/justword/user/
│   │   ├── controller/
│   │   │   └── UserController.java
│   │   ├── entity/
│   │   │   └── User.java
│   │   ├── mapper/
│   │   │   └── UserMapper.java
│   │   ├── service/
│   │   │   └── UserService.java
│   │   └── UserApplication.java
│   ├── src/main/resources/
│   │   └── application.yml
│   ├── Dockerfile
│   └── pom.xml
│
├── justword-content/            # 内容服务
│   ├── src/main/java/com/justword/content/
│   │   ├── config/
│   │   │   └── RabbitMQConfig.java
│   │   ├── controller/
│   │   │   └── ContentController.java
│   │   ├── entity/
│   │   │   └── Content.java
│   │   ├── listener/
│   │   │   └── ContentListener.java    # RabbitMQ 消息监听
│   │   ├── mapper/
│   │   │   └── ContentMapper.java
│   │   ├── service/
│   │   │   └── ContentService.java
│   │   └── ContentApplication.java
│   ├── src/main/resources/
│   │   └── application.yml
│   ├── Dockerfile
│   └── pom.xml
│
├── frontend/                    # 前端项目
│   ├── src/
│   │   ├── api/                 # API 接口
│   │   │   ├── auth.ts
│   │   │   ├── content.ts
│   │   │   ├── request.ts
│   │   │   └── user.ts
│   │   ├── router/              # 路由配置
│   │   │   └── index.ts
│   │   ├── stores/              # Pinia 状态管理
│   │   │   └── user.ts
│   │   ├── styles/              # 样式文件
│   │   │   └── index.scss       # 红白主题
│   │   ├── types/               # TypeScript 类型定义
│   │   │   ├── content.ts
│   │   │   └── user.ts
│   │   ├── views/               # 页面组件
│   │   │   ├── Home.vue         # 首页
│   │   │   ├── Login.vue        # 登录页
│   │   │   ├── Register.vue    # 注册页
│   │   │   ├── Create.vue       # 创作页
│   │   │   └── Profile.vue      # 个人中心
│   │   ├── App.vue
│   │   └── main.ts
│   ├── index.html
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   ├── Dockerfile
│   └── nginx.conf
│
├── sql/                         # 数据库脚本
│   ├── init.sql                 # 数据库初始化
│   └── nacos-mysql.sql         # Nacos 数据库（可选）
│
├── nacos-config-examples/       # Nacos 配置示例
│   ├── gateway-config.yml
│   ├── auth-config.yml
│   ├── user-config.yml
│   ├── content-config.yml
│   └── README.md
│
├── scripts/                     # 启动脚本
│   ├── start-services.bat       # Windows 启动脚本
│   ├── stop-services.bat        # Windows 停止脚本
│   └── check-services.bat      # Windows 检查脚本
│
├── docker-compose.yml           # Docker 编排配置
├── pom.xml                      # Maven 父 POM
├── README.md                    # 项目说明文档
├── QUICKSTART.md                # 快速开始指南
├── CHANGELOG.md                 # 更新日志
└── .gitignore                   # Git 忽略文件
```

## 模块说明

### justword-common
公共模块，包含：
- 统一响应格式（Result）
- 统一异常处理（GlobalExceptionHandler）
- 公共 DTO（UserDTO、ContentDTO）
- JWT 工具类

### justword-gateway
API 网关，负责：
- 路由转发（/api/** → 对应微服务）
- JWT 鉴权（AuthGlobalFilter）
- 限流保护（RateLimitFilter，基于 Redis）
- CORS 跨域处理

### justword-auth
认证服务，提供：
- 用户注册
- 用户登录（JWT 签发）
- Token 刷新
- 用户登出

### justword-user
用户服务，提供：
- 用户信息查询
- 用户信息更新

### justword-content
内容服务，提供：
- 内容创建
- 内容列表（分页）
- 内容详情
- 内容更新
- 内容删除
- 浏览量统计（异步，RabbitMQ）

### frontend
前端应用，包含：
- 首页（内容列表）
- 登录/注册
- 创作页面
- 个人中心
- 红白主题 UI

## 数据流

1. **用户请求流程**
   ```
   前端 → Gateway (鉴权/限流) → 微服务 → 数据库/Redis
   ```

2. **认证流程**
   ```
   登录 → Auth 服务 → 验证密码 → 签发 JWT → 存储 Refresh Token (Redis)
   ```

3. **内容发布流程**
   ```
   创建内容 → Content 服务 → 保存数据库 → 返回结果
   ```

4. **浏览量统计流程**
   ```
   查看内容 → Content 服务 → 发送消息到 RabbitMQ → 异步更新浏览量
   ```

## 配置说明

### 本地配置
各服务的 `application.yml` 包含基础配置，可通过环境变量覆盖。

### Nacos 配置
动态配置通过 Nacos 管理，配置文件：
- `gateway-config.yml` - 网关路由配置
- `{service-name}-config.yml` - 各服务自定义配置

### 环境变量
支持通过环境变量配置：
- `NACOS_SERVER_ADDR` - Nacos 地址
- `MYSQL_HOST` - MySQL 主机
- `REDIS_HOST` - Redis 主机
- `RABBITMQ_HOST` - RabbitMQ 主机
- `SWAGGER_ENABLED` - 是否启用 Swagger

## 开发规范

1. **代码规范**
   - 使用 Lombok 简化 POJO
   - 统一使用 Result 响应格式
   - 统一异常处理
   - 使用 MyBatis-Plus 进行数据库操作

2. **API 规范**
   - 统一前缀：`/api/{service-name}/**`
   - 统一响应：`{code, message, data}`
   - 使用 Swagger 文档

3. **命名规范**
   - 包名：小写，使用点分隔
   - 类名：大驼峰
   - 方法名：小驼峰
   - 常量：全大写下划线分隔




















