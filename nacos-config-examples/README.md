# Nacos 配置说明

这些是 Nacos 配置中心的配置示例文件。

## 配置步骤

1. 启动 Nacos 服务（默认地址：http://localhost:8848/nacos）
2. 登录 Nacos 控制台（默认账号/密码：nacos/nacos）
3. 进入 **配置管理** -> **配置列表**
4. 点击 **+** 按钮创建新配置
5. 按照以下配置创建：

### 必须创建的配置

| Data ID | Group | 说明 |
|---------|-------|------|
| gateway-config.yml | DEFAULT_GROUP | Gateway 路由配置 |
| auth-config.yml | DEFAULT_GROUP | 认证服务配置（可选） |
| user-config.yml | DEFAULT_GROUP | 用户服务配置（可选） |
| content-config.yml | DEFAULT_GROUP | 内容服务配置（可选） |
| justword-message-dev.yaml | DEFAULT_GROUP | 消息服务配置（可选） |

### 配置格式

- **Data ID**: 配置文件名（如 `gateway-config.yml`）
- **Group**: `DEFAULT_GROUP`
- **配置格式**: `YAML`
- **配置内容**: 复制对应示例文件的内容

## 注意事项

- 所有服务都会从 Nacos 加载对应的配置文件
- 配置文件支持动态刷新（`refresh: true`）
- 如果某个服务的配置文件不存在，服务仍可正常启动，但会使用本地 `application.yml` 中的配置




















