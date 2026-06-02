package com.opencod.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencod.model.dto.Result;
import com.opencod.model.entity.User;
import com.opencod.model.vo.UserVO;
import com.opencod.service.AuthService;
import com.opencod.service.MatchService;
import com.opencod.service.UserService;
import com.opencod.service.VipService;
import com.opencod.websocket.ChatWebSocketHandler;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/match")
public class MatchController {

    @Autowired
    private MatchService matchService;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private VipService vipService;

    @Autowired
    private ChatWebSocketHandler webSocketHandler;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping("/start")
    public Result<Void> startMatch(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        User user = userService.findById(userId);
        if (user == null) return Result.error("用户不存在");
        if (user.getStatus() == 1) {
            return Result.error("账号已被封禁");
        }

        matchService.addToQueue(user);
        return Result.success();
    }

    @PostMapping("/cancel")
    public Result<Void> cancelMatch(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        matchService.cancelMatch(userId);
        return Result.success();
    }

    /**
     * 暗号匹配 - 输入相同暗号的两人自动配对
     */
    @PostMapping("/secret")
    public Result<Map<String, Object>> secretMatch(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        if (userId == null) return Result.error(401, "未登录");
        User user = userService.findById(userId);
        if (user == null) return Result.error("用户不存在");
        if (user.getStatus() == 1) {
            return Result.error("账号已被封禁");
        }

        String secret = request.get("secret");
        if (secret == null || secret.trim().isEmpty()) {
            return Result.error("请输入暗号");
        }

        Map<String, Object> result = matchService.secretMatch(userId, secret.trim());
        if (result != null) {
            // 匹配成功，通过 WebSocket 通知双方
            Long partnerId = (Long) result.get("partnerId");
            Long sessionId = (Long) result.get("sessionId");

            try {
                // 通知当前用户
                User partner = userService.findById(partnerId);
                if (partner != null) {
                    Map<String, Object> partnerInfo = Map.of(
                        "nickname", partner.getNickname(),
                        "signature", partner.getSignature() != null ? partner.getSignature() : "",
                        "gender", partner.getGender(),
                        "ageGroup", userService.getAgeGroupText(partner.getBirthYear()),
                        "city", partner.getCity() != null ? partner.getCity() : "未知"
                    );
                    webSocketHandler.sendToUser(userId, objectMapper.writeValueAsString(Map.of(
                        "type", "SECRET_MATCHED",
                        "partner", partnerInfo,
                        "sessionId", sessionId
                    )));
                }

                // 通知对方
                User currentUser = userService.findById(userId);
                if (currentUser != null) {
                    Map<String, Object> currentUserInfo = Map.of(
                        "nickname", currentUser.getNickname(),
                        "signature", currentUser.getSignature() != null ? currentUser.getSignature() : "",
                        "gender", currentUser.getGender(),
                        "ageGroup", userService.getAgeGroupText(currentUser.getBirthYear()),
                        "city", currentUser.getCity() != null ? currentUser.getCity() : "未知"
                    );
                    webSocketHandler.sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
                        "type", "SECRET_MATCHED",
                        "partner", currentUserInfo,
                        "sessionId", sessionId
                    )));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }

            return Result.success(result);
        } else {
            // 加入等待队列
            return Result.success(null);
        }
    }

    /**
     * 取消暗号匹配
     */
    @PostMapping("/secret/cancel")
    public Result<Void> cancelSecretMatch(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        if (userId == null) return Result.error(401, "未登录");
        String secret = request.get("secret");
        if (secret == null) return Result.error("请输入暗号");
        matchService.cancelSecretMatch(userId, secret);
        return Result.success();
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
