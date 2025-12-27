# 登录请求流程图

## 完整登录流程

```
┌─────────────────────────────────────────────────────────────────────────┐
│                          前端浏览器 (http://127.0.0.1:3000)              │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ 1. 用户点击"登录"按钮
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Login.vue - handleLogin()                                              │
│  ├─ 表单验证 (formRef.value.validate)                                   │
│  ├─ 设置 loading = true                                                 │
│  └─ 调用 userStore.loginAction(username, password)                       │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  stores/user.ts - loginAction()                                         │
│  └─ 调用 login(username, password) from @/api/auth                      │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  api/auth.ts - login()                                                  │
│  └─ return request.post<LoginResponse>('/auth/login', {username, pwd})  │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  api/request.ts - axios.create({baseURL: '/api'})                       │
│                                                                          │
│  【请求拦截器】request.interceptors.request.use()                        │
│  ├─ 检查 localStorage.getItem('accessToken')                            │
│  ├─ 如果有 token，添加 Header: Authorization: Bearer {token}            │
│  └─ 登录时没有 token，所以不添加                                         │
│                                                                          │
│  └─ axios.post('/api/auth/login', {username, password})                 │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ HTTP POST
                                    │ URL: http://127.0.0.1:3000/api/auth/login
                                    │ Body: {username: "admin", password: "123456"}
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Vite Dev Server (http://127.0.0.1:3000)                                │
│  vite.config.ts - proxy 配置                                             │
│  ├─ 匹配路径: /api/**                                                   │
│  ├─ 代理目标: http://localhost:8080                                     │
│  ├─ changeOrigin: true                                                  │
│  └─ 转发请求到: http://localhost:8080/api/auth/login                    │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ HTTP POST (代理转发)
                                    │ URL: http://localhost:8080/api/auth/login
                                    │ Body: {username: "admin", password: "123456"}
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Spring Cloud Gateway (http://localhost:8080)                            │
│                                                                          │
│  【过滤器链执行顺序】                                                     │
│                                                                          │
│  1. RateLimitFilter (Order: -200)                                      │
│     ├─ 获取客户端 IP                                                     │
│     ├─ 构建 Redis Key: rate_limit:{IP}                                  │
│     ├─ 执行 Lua 脚本限流检查                                             │
│     ├─ 如果超过限制 → 返回 429 Too Many Requests                         │
│     └─ 如果未超过 → 继续下一个过滤器                                     │
│                                                                          │
│  2. AuthGlobalFilter (Order: -100)                                      │
│     ├─ 获取请求路径: /api/auth/login                                    │
│     ├─ 检查白名单: ["/api/auth/register", "/api/auth/login", ...]       │
│     ├─ /api/auth/login 在白名单中 ✓                                     │
│     └─ 直接放行，不进行 Token 验证                                       │
│                                                                          │
│  3. Gateway 路由匹配                                                     │
│     ├─ 匹配规则: Path=/api/auth/**                                      │
│     ├─ 目标服务: lb://justword-auth (通过 Nacos 服务发现)               │
│     ├─ StripPrefix=1 (移除 /api 前缀)                                   │
│     └─ 转发到: http://justword-auth/auth/login                          │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ HTTP POST (服务间调用)
                                    │ URL: http://justword-auth/auth/login
                                    │ Body: {username: "admin", password: "123456"}
                                    │ (已移除 /api 前缀)
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  justword-auth 服务 (通过 Nacos 服务发现)                                │
│                                                                          │
│  AuthController - login()                                                │
│  ├─ @PostMapping("/login")                                              │
│  ├─ 接收请求体: LoginRequest {username, password}                       │
│  └─ 调用 authService.login(username, password)                          │
│                                                                          │
│  AuthService - login()                                                   │
│  ├─ 查询用户: userMapper.selectOne(queryWrapper)                        │
│  ├─ 验证密码: passwordEncoder.matches(password, user.password)         │
│  ├─ 生成 AccessToken: JwtUtil.generateAccessToken(userId, username)     │
│  ├─ 生成 RefreshToken: JwtUtil.generateRefreshToken(userId, username)    │
│  ├─ 存储 RefreshToken 到 Redis:                                         │
│  │    Key: refresh_token:{userId}                                       │
│  │    Value: refreshToken                                               │
│  │    Expire: 7 days                                                     │
│  └─ 返回结果:                                                            │
│      {                                                                   │
│        accessToken: "eyJhbGc...",                                       │
│        refreshToken: "eyJhbGc...",                                       │
│        tokenType: "Bearer",                                              │
│        expiresIn: 7200,                                                  │
│        user: {id, username, nickname, ...}                               │
│      }                                                                   │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ HTTP 200 OK
                                    │ Response Body: {
                                    │   code: 200,
                                    │   message: "操作成功",
                                    │   data: {
                                    │     accessToken: "...",
                                    │     refreshToken: "...",
                                    │     tokenType: "Bearer",
                                    │     expiresIn: 7200,
                                    │     user: {...}
                                    │   }
                                    │ }
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Spring Cloud Gateway                                                   │
│  └─ 将响应原样返回给前端                                                 │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ HTTP 200 OK
                                    │ Response Body: {...}
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Vite Dev Server                                                        │
│  └─ 将响应原样返回给浏览器                                               │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ HTTP 200 OK
                                    │ Response Body: {...}
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  api/request.ts - 响应拦截器                                             │
│  request.interceptors.response.use()                                    │
│  ├─ 检查 response.data.code === 200                                     │
│  ├─ 如果 code === 200 → 返回 response                                    │
│  └─ 如果 code !== 200 → 显示错误消息并 reject                            │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  stores/user.ts - loginAction()                                         │
│  ├─ 接收响应: response.data                                             │
│  ├─ 保存 token: token.value = response.data.accessToken                 │
│  ├─ 保存 refreshToken: refreshTokenValue.value = ...                    │
│  ├─ 保存用户信息: user.value = response.data.user                       │
│  ├─ 存储到 localStorage:                                                │
│  │    localStorage.setItem('accessToken', token)                        │
│  │    localStorage.setItem('refreshToken', refreshToken)                │
│  └─ 返回成功                                                             │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  Login.vue - handleLogin()                                              │
│  ├─ 显示成功消息: ElMessage.success('登录成功')                         │
│  ├─ 获取重定向路径: route.query.redirect                                │
│  └─ 跳转页面: router.push(redirect || '/')                              │
└─────────────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────┐
│  用户界面                                                               │
│  └─ 跳转到首页 (/) 或指定的重定向页面                                    │
└─────────────────────────────────────────────────────────────────────────┘
```

## 关键组件说明

### 1. 前端层
- **Login.vue**: 登录页面组件，处理用户交互
- **stores/user.ts**: Pinia 状态管理，管理用户登录状态
- **api/auth.ts**: API 接口封装
- **api/request.ts**: Axios 请求封装，包含请求/响应拦截器
- **Vite Dev Server**: 开发服务器，提供代理功能

### 2. 网关层 (Gateway)
- **RateLimitFilter**: 限流过滤器，基于 Redis 的滑动窗口限流
- **AuthGlobalFilter**: 认证过滤器，检查白名单和 Token 验证
- **路由配置**: 从 Nacos 加载，将请求路由到对应的微服务

### 3. 服务层
- **justword-auth**: 认证服务，处理用户登录逻辑
- **AuthController**: 接收登录请求
- **AuthService**: 业务逻辑处理（验证密码、生成 Token）
- **UserMapper**: 数据库查询
- **Redis**: 存储 RefreshToken

## 数据流向

```
浏览器 → Vite代理 → Gateway → Auth服务 → 数据库/Redis
         (3000)    (8080)    (8081)
```

## 安全机制

1. **限流保护**: RateLimitFilter 防止恶意请求
2. **白名单机制**: AuthGlobalFilter 允许登录接口无需 Token
3. **密码加密**: BCrypt 加密存储
4. **Token 机制**: JWT AccessToken + RefreshToken
5. **Token 存储**: RefreshToken 存储在 Redis，支持过期管理

## 错误处理

- **401 未授权**: Token 无效或过期，自动尝试刷新 Token
- **403 禁止访问**: 无权限访问资源
- **429 限流**: 请求过于频繁
- **500 服务器错误**: 后端服务异常




















