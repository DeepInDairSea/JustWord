# JWT Token 生成工具

## 后端 JWT 规则

根据 `JwtUtil.java` 的配置：

- **Secret Key**: `justword-secret-key-for-jwt-token-generation-please-change-in-production`
- **算法**: HS256 (HMAC SHA-256)
- **AccessToken 过期时间**: 2小时
- **RefreshToken 过期时间**: 7天

## Token 结构

```json
{
  "sub": "用户ID（字符串）",
  "username": "用户名",
  "iat": 签发时间（Unix 时间戳，秒）,
  "exp": 过期时间（Unix 时间戳，秒）
}
```

## 使用在线工具生成 Token

### 方法一：使用 jwt.io

1. 访问 https://jwt.io
2. 在 **PAYLOAD** 部分输入：
```json
{
  "sub": "1",
  "username": "admin",
  "iat": 1732500000,
  "exp": 1732507200
}
```

3. 在 **VERIFY SIGNATURE** 部分：
   - Algorithm: `HS256`
   - Secret: `justword-secret-key-for-jwt-token-generation-please-change-in-production`

4. 左侧会自动生成 Token

### 方法二：使用 Java 代码生成（临时测试）

创建一个临时的测试类：

```java
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public class TokenGenerator {
    private static final String SECRET = "justword-secret-key-for-jwt-token-generation-please-change-in-production";
    private static final long ACCESS_TOKEN_EXPIRE = 2 * 60 * 60 * 1000L; // 2小时
    
    public static void main(String[] args) {
        Long userId = 1L;
        String username = "admin";
        
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + ACCESS_TOKEN_EXPIRE);
        
        String token = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(expireDate)
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
        
        System.out.println("AccessToken: " + token);
    }
}
```

## 示例 Token（测试用）

**注意**: 以下 token 是基于当前时间生成的示例，实际使用时需要重新生成。

### AccessToken (userId=1, username=admin, 2小时有效)

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwidXNlcm5hbWUiOiJhZG1pbiIsImlhdCI6MTczMjUwMDAwMCwiZXhwIjoxNzMyNTA3MjAwfQ.example_signature_here
```

### RefreshToken (userId=1, username=admin, 7天有效)

```
eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIiwidXNlcm5hbWUiOiJhZG1pbiIsImlhdCI6MTczMjUwMDAwMCwiZXhwIjoxNzMyNTY0MDAwMH0.example_signature_here
```

## 验证 Token

可以使用以下方式验证 token：

1. **使用 jwt.io**: 将 token 粘贴到左侧，会自动解析
2. **使用后端代码**: 调用 `JwtUtil.parseToken(token)` 方法

## 注意事项

1. Token 中的时间戳（iat, exp）是动态的，每次生成都会不同
2. 实际使用时，应该通过后端接口获取 token，而不是手动生成
3. 生产环境请修改 SECRET 密钥




















