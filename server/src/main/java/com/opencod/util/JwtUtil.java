package com.opencod.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * JWT 工具类 - 用于生成和验证 JSON Web Token
 * 
 * Token 类型：
 * 1. Access Token：短期有效（2小时），用于 API 认证
 * 2. Refresh Token：长期有效（7天），用于刷新 Access Token
 * 
 * Token 结构：
 * - Header：算法和类型
 * - Payload：用户ID、类型、过期时间
 * - Signature：使用 HMAC-SHA256 签名
 */
@Component
public class JwtUtil {

    // JWT 签名密钥（从配置文件读取）
    @Value("${opencod.jwt.secret}")
    private String secret;

    // Access Token 有效期（毫秒）
    @Value("${opencod.jwt.access-token-expire}")
    private long accessTokenExpire;

    // Refresh Token 有效期（毫秒）
    @Value("${opencod.jwt.refresh-token-expire}")
    private long refreshTokenExpire;

    /**
     * 获取签名密钥
     */
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 生成 Access Token
     * 
     * @param userId 用户ID
     * @return JWT token 字符串
     */
    public String generateAccessToken(Long userId) {
        return Jwts.builder()
                .subject(userId.toString())           // 用户ID作为 subject
                .claim("type", "access")              // 自定义字段：token 类型
                .issuedAt(new Date())                  // 签发时间
                .expiration(new Date(System.currentTimeMillis() + accessTokenExpire))  // 过期时间
                .signWith(getSigningKey())             // 签名
                .compact();
    }

    /**
     * 生成 Refresh Token
     * 
     * @param userId 用户ID
     * @return JWT token 字符串
     */
    public String generateRefreshToken(Long userId) {
        return Jwts.builder()
                .subject(userId.toString())
                .claim("type", "refresh")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshTokenExpire))
                .signWith(getSigningKey())
                .compact();
    }

    /**
     * 从 Token 中提取用户ID
     * 
     * @param token JWT token
     * @return 用户ID
     */
    public Long getUserIdFromToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
        return Long.parseLong(claims.getSubject());
    }

    /**
     * 验证 Token 是否有效
     * 
     * @param token JWT token
     * @return true：有效；false：无效或已过期
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            // 验证失败（签名不匹配、已过期等）
            return false;
        }
    }
}
