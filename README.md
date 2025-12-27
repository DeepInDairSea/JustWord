# 只言（JustWord）

一个简洁而富有美感的文字创作与分享平台（类似轻量级博客/语录社区）

## 项目简介

只言（JustWord）是一个现代化的全栈 Web 应用，采用微服务架构，提供简洁优雅的文字创作与分享功能。

## 技术栈

### 后端
- **Java 17** + **Spring Boot 3.2+**
- **Spring Cloud 2023.x** 微服务架构
- **Spring Cloud Gateway** - API 网关（JWT 鉴权、Redis 限流）
- **Spring Security + JWT** - 无状态认证
- **Nacos** - 服务注册与配置中心
- **Redis** - 缓存、会话、限流
- **MySQL** - 主数据库
- **MyBatis-Plus 3.5.5+** - ORM 框架
- **RabbitMQ** - 异步消息处理
- **HikariCP** - 数据库连接池（Spring Boot 默认）

### 前端
- **Vue 3** + **TypeScript**
- **Vite** - 构建工具
- **Pinia** - 状态管理
- **Vue Router** - 路由管理
- **Element Plus** - UI 组件库
- **红白主题** - 优雅的视觉设计

## 项目结构

```
JustWord/
├── justword-common/          # 公共模块（工具类、DTO、异常处理）
├── justword-gateway/         # API 网关（路由、鉴权、限流）
├── justword-auth/            # 认证服务（注册、登录、JWT 签发）
├── justword-user/            # 用户服务（用户资料管理）
├── justword-content/         # 内容服务（文字片段 CRUD）
├── frontend/                 # 前端项目（Vue 3）
├── sql/                      # 数据库初始化脚本
└── docker-compose.yml        # Docker 编排配置
```

## 快速开始

### 前置要求

- JDK 17+
- Maven 3.6+
- Node.js 20+
- Docker & Docker Compose（可选）

### 方式一：Docker Compose 一键启动（推荐）

1. **启动基础设施服务**

```bash
docker-compose up -d nacos mysql redis rabbitmq
```

等待服务启动完成（约 30-60 秒）

2. **初始化 Nacos 配置**

访问 http://localhost:8848/nacos，默认账号/密码：`nacos/nacos`

在配置管理 -> 配置列表中创建以下配置：

**gateway-config.yml (DEFAULT_GROUP)**
```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: justword-auth
          uri: lb://justword-auth
          predicates:
            - Path=/api/auth/**
          filters:
            - StripPrefix=1
        - id: justword-user
          uri: lb://justword-user
          predicates:
            - Path=/api/user/**
          filters:
            - StripPrefix=1
        - id: justword-content
          uri: lb://justword-content
          predicates:
            - Path=/api/content/**
          filters:
            - StripPrefix=1
```

**auth-config.yml (DEFAULT_GROUP)**
```yaml
# 认证服务配置（可根据需要添加）
```

**user-config.yml (DEFAULT_GROUP)**
```yaml
# 用户服务配置（可根据需要添加）
```

**content-config.yml (DEFAULT_GROUP)**
```yaml
# 内容服务配置（可根据需要添加）
```

3. **构建并启动所有服务**

```bash
# 构建后端服务
mvn clean package -DskipTests

# 启动所有服务
docker-compose up -d
```

4. **启动前端**

```bash
cd frontend
npm install
npm run dev
```

### 方式二：本地开发启动

1. **启动基础设施**

使用 Docker Compose 启动基础设施服务：

```bash
docker-compose up -d nacos mysql redis rabbitmq
```

2. **初始化数据库**

执行 `sql/init.sql` 脚本初始化数据库。

3. **配置 Nacos**

按照方式一中的步骤配置 Nacos。

4. **启动后端服务**

按以下顺序启动服务：

```bash
# 1. 启动认证服务
cd justword-auth
mvn spring-boot:run

# 2. 启动用户服务
cd justword-user
mvn spring-boot:run

# 3. 启动内容服务
cd justword-content
mvn spring-boot:run

# 4. 启动网关服务
cd justword-gateway
mvn spring-boot:run
```

5. **启动前端**

```bash
cd frontend
npm install
npm run dev
```

## 服务端口

| 服务 | 端口 | 说明 |
|------|------|------|
| Gateway | 8080 | API 网关 |
| Auth | 8081 | 认证服务 |
| User | 8082 | 用户服务 |
| Content | 8083 | 内容服务 |
| Frontend | 3000 | 前端应用 |
| Nacos | 8848 | 服务注册中心 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存 |
| RabbitMQ | 5672 | 消息队列 |
| RabbitMQ Management | 15672 | 管理界面 |

## 测试账号

数据库初始化脚本已包含测试账号：

- **用户名**: `admin` / **密码**: `123456`
- **用户名**: `test` / **密码**: `123456`

## API 文档

启动服务后，访问以下地址查看 API 文档：

- 认证服务: http://localhost:8081/doc.html
- 用户服务: http://localhost:8082/doc.html
- 内容服务: http://localhost:8083/doc.html

> 注意：Swagger 仅在开发环境启用，生产环境请关闭。

## 架构说明

### 微服务架构

```
┌─────────┐
│ Frontend│ (Vue 3)
└────┬────┘
     │ HTTP
     ▼
┌─────────────┐
│   Gateway   │ (Spring Cloud Gateway)
│  - 路由转发  │
│  - JWT 鉴权  │
│  - 限流      │
└─────┬───────┘
      │
      ├──────────┬──────────┬──────────┐
      ▼          ▼          ▼          ▼
┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐
│  Auth   │ │  User   │ │ Content │ │  ...    │
└────┬────┘ └────┬────┘ └────┬────┘ └─────────┘
     │           │           │
     └───────────┴───────────┴──────────┐
                                         ▼
                              ┌──────────────────┐
                              │  Nacos Discovery  │
                              └──────────────────┘
```

### 数据流

1. **用户请求** → Gateway（鉴权、限流）→ 微服务
2. **认证流程**：注册/登录 → Auth 服务 → 签发 JWT → 存储 Refresh Token 到 Redis
3. **内容发布**：Content 服务 → 异步更新浏览量（RabbitMQ）

## 配置说明

### 环境变量

所有服务支持通过环境变量配置，主要配置项：

- `NACOS_SERVER_ADDR`: Nacos 服务器地址（默认: localhost:8848）
- `MYSQL_HOST`: MySQL 主机（默认: localhost）
- `MYSQL_PORT`: MySQL 端口（默认: 3306）
- `MYSQL_DATABASE`: 数据库名（默认: justword）
- `MYSQL_USERNAME`: 数据库用户名（默认: root）
- `MYSQL_PASSWORD`: 数据库密码（默认: root）
- `REDIS_HOST`: Redis 主机（默认: localhost）
- `REDIS_PORT`: Redis 端口（默认: 6379）
- `RABBITMQ_HOST`: RabbitMQ 主机（默认: localhost）
- `SWAGGER_ENABLED`: 是否启用 Swagger（默认: true）

### Nacos 配置

所有服务的配置通过 Nacos 统一管理，配置文件格式为 `{service-name}-config.yml`。

## 开发指南

### 添加新服务

1. 在父 POM 的 `<modules>` 中添加新模块
2. 创建新模块的 `pom.xml`，继承父 POM
3. 创建启动类和配置文件
4. 在 Gateway 中添加路由规则
5. 在 Nacos 中创建对应配置

### 前端开发

```bash
cd frontend
npm install
npm run dev
```

### 后端开发

使用 IDE 直接运行各服务的 `*Application.java` 主类即可。

## 部署

### 生产环境部署

1. **修改配置**
   - 更新 JWT Secret（`JwtUtil.java`）
   - 关闭 Swagger（设置 `SWAGGER_ENABLED=false`）
   - 配置生产环境数据库、Redis 等

2. **构建镜像**
   ```bash
   mvn clean package -DskipTests
   docker-compose build
   ```

3. **启动服务**
   ```bash
   docker-compose up -d
   ```

## 常见问题

### 1. Nacos 连接失败

确保 Nacos 服务已启动，检查 `NACOS_SERVER_ADDR` 配置是否正确。

### 2. 数据库连接失败

检查 MySQL 服务是否启动，确认数据库已初始化。

### 3. 前端请求 401

检查 Token 是否有效，确认 Gateway 的 JWT 验证逻辑。

### 4. 服务注册失败

确认 Nacos 服务正常运行，检查服务配置中的 Nacos 地址。

## 许可证

MIT License

## 贡献

欢迎提交 Issue 和 Pull Request！

## 联系方式

如有问题，请提交 Issue 或联系项目维护者。

---

**只言** - 让文字回归本真，让分享变得简单。




















