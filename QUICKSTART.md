# 快速开始指南

## 前置准备

1. **安装 JDK 17+**
   ```bash
   java -version
   ```

2. **安装 Maven 3.6+**
   ```bash
   mvn -version
   ```

3. **安装 Node.js 20+**
   ```bash
   node -v
   npm -v
   ```

4. **安装 Docker & Docker Compose**（用于启动基础设施）

## 方式一：Docker Compose 一键启动（推荐）

### 1. 启动基础设施

```bash
# 启动 Nacos、MySQL、Redis、RabbitMQ
docker-compose up -d nacos mysql redis rabbitmq
```

等待 30-60 秒，确保所有服务启动完成。

### 2. 配置 Nacos

1. 访问 http://localhost:8848/nacos
2. 登录（默认账号/密码：`nacos/nacos`）
3. 进入 **配置管理** -> **配置列表**
4. 创建以下配置（参考 `nacos-config-examples/` 目录下的示例）：
   - `gateway-config.yml` (DEFAULT_GROUP)
   - `auth-config.yml` (DEFAULT_GROUP) - 可选
   - `user-config.yml` (DEFAULT_GROUP) - 可选
   - `content-config.yml` (DEFAULT_GROUP) - 可选

### 3. 构建后端服务

```bash
# 在项目根目录执行
mvn clean package -DskipTests
```

### 4. 启动所有服务

```bash
docker-compose up -d
```

### 5. 启动前端

```bash
cd frontend
npm install
npm run dev
```

### 6. 访问应用

- 前端：http://localhost:3000
- API 网关：http://localhost:8080
- Nacos 控制台：http://localhost:8848/nacos
- RabbitMQ 管理：http://localhost:15672 (guest/guest)

## 方式二：本地开发启动

### 1. 启动基础设施

```bash
docker-compose up -d nacos mysql redis rabbitmq
```

### 2. 初始化数据库

执行 `sql/init.sql` 脚本创建数据库和表。

### 3. 配置 Nacos

同方式一的步骤 2。

### 4. 启动后端服务

按顺序启动（每个服务一个终端窗口）：

```bash
# 终端 1 - 认证服务
cd justword-auth
mvn spring-boot:run

# 终端 2 - 用户服务
cd justword-user
mvn spring-boot:run

# 终端 3 - 内容服务
cd justword-content
mvn spring-boot:run

# 终端 4 - 网关服务
cd justword-gateway
mvn spring-boot:run
```

### 5. 启动前端

```bash
cd frontend
npm install
npm run dev
```

## 测试账号

- 用户名：`admin`，密码：`123456`
- 用户名：`test`，密码：`123456`

## 验证服务状态

### 检查服务注册

访问 Nacos 控制台 -> **服务管理** -> **服务列表**，应该看到：
- `justword-gateway`
- `justword-auth`
- `justword-user`
- `justword-content`

### 检查 API 文档

- 认证服务：http://localhost:8081/doc.html
- 用户服务：http://localhost:8082/doc.html
- 内容服务：http://localhost:8083/doc.html

### 测试 API

```bash
# 注册用户
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"123456","nickname":"测试用户"}'

# 登录
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"123456"}'

# 获取内容列表（无需登录）
curl http://localhost:8080/api/content/list?page=1&size=10
```

## 常见问题

### 1. Nacos 连接失败

- 检查 Nacos 是否启动：`docker ps | grep nacos`
- 检查端口 8848 是否被占用
- 确认环境变量 `NACOS_SERVER_ADDR` 配置正确

### 2. 数据库连接失败

- 检查 MySQL 是否启动：`docker ps | grep mysql`
- 确认数据库已初始化（执行 `sql/init.sql`）
- 检查数据库连接配置

### 3. 服务注册失败

- 确认 Nacos 服务正常运行
- 检查服务配置中的 Nacos 地址
- 查看服务日志排查问题

### 4. 前端请求 401

- 检查 Token 是否有效
- 确认 Gateway 的 JWT 验证逻辑
- 查看浏览器控制台和网络请求

## 下一步

- 查看 [README.md](README.md) 了解项目详细说明
- 查看 [nacos-config-examples/](nacos-config-examples/) 了解 Nacos 配置
- 开始开发你的功能！

