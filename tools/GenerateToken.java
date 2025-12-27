import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT Token 生成工具（临时测试用）
 * 使用方法：直接运行 main 方法即可生成 token
 */
public class GenerateToken {
    private static final String SECRET = "justword-secret-key-for-jwt-token-generation-please-change-in-production";
    private static final long ACCESS_TOKEN_EXPIRE = 2 * 60 * 60 * 1000L; // 2小时
    private static final long REFRESH_TOKEN_EXPIRE = 7 * 24 * 60 * 60 * 1000L; // 7天
    
    public static void main(String[] args) {
        // 测试用户信息
        Long userId = 1L;
        String username = "admin";
        
        // 生成 AccessToken
        String accessToken = generateAccessToken(userId, username);
        System.out.println("=== AccessToken (2小时有效) ===");
        System.out.println(accessToken);
        System.out.println();
        
        // 生成 RefreshToken
        String refreshToken = generateRefreshToken(userId, username);
        System.out.println("=== RefreshToken (7天有效) ===");
        System.out.println(refreshToken);
        System.out.println();
        
        // 解析验证
        System.out.println("=== Token 信息 ===");
        System.out.println("用户ID: " + getUserId(accessToken));
        System.out.println("用户名: " + getUsername(accessToken));
        System.out.println("是否过期: " + isTokenExpired(accessToken));
    }
    
    private static String generateAccessToken(Long userId, String username) {
        return generateToken(userId, username, ACCESS_TOKEN_EXPIRE);
    }
    
    private static String generateRefreshToken(Long userId, String username) {
        return generateToken(userId, username, REFRESH_TOKEN_EXPIRE);
    }
    
    private static String generateToken(Long userId, String username, long expire) {
        Date now = new Date();
        Date expireDate = new Date(now.getTime() + expire);
        
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .issuedAt(now)
                .expiration(expireDate)
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }
    
    private static Long getUserId(String token) {
        try {
            String subject = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getSubject();
            return Long.parseLong(subject);
        } catch (Exception e) {
            return null;
        }
    }
    
    private static String getUsername(String token) {
        try {
            return Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .get("username", String.class);
        } catch (Exception e) {
            return null;
        }
    }
    
    private static boolean isTokenExpired(String token) {
        try {
            Date expiration = Jwts.parser()
                    .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload()
                    .getExpiration();
            return expiration.before(new Date());
        } catch (Exception e) {
            return true;
        }
    }
}




















