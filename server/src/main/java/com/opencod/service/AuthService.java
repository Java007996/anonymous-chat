package com.opencod.service;

import com.opencod.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class AuthService {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public String generateAccessToken(Long userId) {
        return jwtUtil.generateAccessToken(userId);
    }

    public String generateRefreshToken(Long userId) {
        String refreshToken = jwtUtil.generateRefreshToken(userId);
        redisTemplate.opsForValue().set("auth:refresh:" + userId, refreshToken, 7, TimeUnit.DAYS);
        return refreshToken;
    }

    public void storeAccessToken(Long userId, String token) {
        redisTemplate.opsForValue().set("auth:token:" + userId, token, 2, TimeUnit.HOURS);
    }

    public boolean validateAccessToken(String token) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token);
            String stored = (String) redisTemplate.opsForValue().get("auth:token:" + userId);
            return token.equals(stored);
        } catch (Exception e) {
            return false;
        }
    }

    public String refreshAccessToken(String refreshToken) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(refreshToken);
            String stored = (String) redisTemplate.opsForValue().get("auth:refresh:" + userId);
            if (refreshToken.equals(stored)) {
                String newToken = generateAccessToken(userId);
                storeAccessToken(userId, newToken);
                return newToken;
            }
        } catch (Exception e) {
            // token invalid
        }
        return null;
    }

    public Long getUserIdFromToken(String token) {
        return jwtUtil.getUserIdFromToken(token);
    }

    public void invalidateTokens(Long userId) {
        redisTemplate.delete("auth:token:" + userId);
        redisTemplate.delete("auth:refresh:" + userId);
    }
}
