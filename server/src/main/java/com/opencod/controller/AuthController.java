package com.opencod.controller;

import com.opencod.model.dto.Result;
import com.opencod.model.entity.User;
import com.opencod.model.vo.UserVO;
import com.opencod.service.AuthService;
import com.opencod.service.UserService;
import com.opencod.service.VipService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private VipService vipService;

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, Object> request) {
        String username = (String) request.get("username");
        String password = (String) request.get("password");
        String nickname = (String) request.get("nickname");
        Integer gender = (Integer) request.get("gender");
        Short birthYear = Short.parseShort(request.get("birthYear").toString());

        User user = userService.register(username, password, nickname, gender, birthYear);
        String accessToken = authService.generateAccessToken(user.getId());
        String refreshToken = authService.generateRefreshToken(user.getId());
        authService.storeAccessToken(user.getId(), accessToken);

        boolean isVip = vipService.isVip(user.getId());
        long daysRemaining = vipService.getVipDaysRemaining(user.getId());

        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);
        data.put("user", new UserVO(user, isVip, daysRemaining));

        return Result.success(data);
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        String username = (String) request.get("username");
        String password = (String) request.get("password");
        String ip = getClientIp(httpRequest);

        User user = userService.login(username, password, ip);
        String accessToken = authService.generateAccessToken(user.getId());
        String refreshToken = authService.generateRefreshToken(user.getId());
        authService.storeAccessToken(user.getId(), accessToken);

        boolean isVip = vipService.isVip(user.getId());
        long daysRemaining = vipService.getVipDaysRemaining(user.getId());

        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);
        data.put("user", new UserVO(user, isVip, daysRemaining));

        return Result.success(data);
    }

    @PostMapping("/quick-entry")
    public Result<Map<String, Object>> quickEntry() {
        User user = userService.quickEntry();
        String accessToken = authService.generateAccessToken(user.getId());
        String refreshToken = authService.generateRefreshToken(user.getId());
        authService.storeAccessToken(user.getId(), accessToken);

        boolean isVip = vipService.isVip(user.getId());
        long daysRemaining = vipService.getVipDaysRemaining(user.getId());

        Map<String, Object> data = new HashMap<>();
        data.put("accessToken", accessToken);
        data.put("refreshToken", refreshToken);
        data.put("user", new UserVO(user, isVip, daysRemaining));

        return Result.success(data);
    }

    @PostMapping("/upgrade")
    public Result<Void> upgrade(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        String username = (String) request.get("username");
        String password = (String) request.get("password");

        userService.upgradeToFormal(userId, username, password);
        return Result.success();
    }

    @PostMapping("/refresh")
    public Result<Map<String, String>> refresh(@RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        String newAccessToken = authService.refreshAccessToken(refreshToken);

        if (newAccessToken == null) {
            return Result.error(401, "refresh token已过期");
        }

        Map<String, String> data = new HashMap<>();
        data.put("accessToken", newAccessToken);
        return Result.success(data);
    }

    private String getClientIp(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getHeader("X-Real-IP");
        }
        if (ip == null || ip.isEmpty() || "unknown".equalsIgnoreCase(ip)) {
            ip = request.getRemoteAddr();
        }
        if (ip != null && ip.contains(",")) {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return authService.getUserIdFromToken(token);
        }
        return null;
    }
}
