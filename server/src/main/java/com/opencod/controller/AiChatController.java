package com.opencod.controller;

import com.opencod.model.dto.Result;
import com.opencod.model.entity.AiChat;
import com.opencod.model.entity.AiFriend;
import com.opencod.service.AiChatService;
import com.opencod.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
public class AiChatController {

    @Autowired
    private AiChatService aiChatService;

    @Autowired
    private AuthService authService;

    @GetMapping("/friend")
    public Result<Map<String, Object>> getFriend(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        AiFriend friend = aiChatService.getFriend(userId);
        if (friend == null) return Result.success(null);
        Map<String, Object> data = new HashMap<>();
        data.put("characterType", friend.getCharacterType());
        data.put("friendName", friend.getFriendName());
        return Result.success(data);
    }

    @PostMapping("/friend")
    public Result<Map<String, Object>> createFriend(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        if (userId == null) return Result.error(401, "未登录");
        String characterType = request.get("characterType");
        String friendName = request.get("friendName");
        AiFriend friend = aiChatService.getOrCreateFriend(userId, characterType, friendName);
        Map<String, Object> data = new HashMap<>();
        data.put("characterType", friend.getCharacterType());
        data.put("friendName", friend.getFriendName());
        return Result.success(data);
    }

    @PutMapping("/friend")
    public Result<Map<String, Object>> updateFriend(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        if (userId == null) return Result.error(401, "未登录");
        String characterType = request.get("characterType");
        String friendName = request.get("friendName");
        aiChatService.updateFriend(userId, characterType, friendName);
        AiFriend friend = aiChatService.getFriend(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("characterType", friend.getCharacterType());
        data.put("friendName", friend.getFriendName());
        return Result.success(data);
    }

    @DeleteMapping("/friend")
    public Result<Void> deleteFriend(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        aiChatService.deleteFriend(userId);
        return Result.success();
    }

    @PostMapping("/chat")
    public Result<Map<String, Object>> chat(@RequestBody Map<String, String> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        if (userId == null) return Result.error(401, "未登录");
        String message = request.get("message");
        if (message == null || message.trim().isEmpty()) {
            return Result.error("消息不能为空");
        }
        String reply = aiChatService.chat(userId, message.trim());
        int remaining = aiChatService.getRemainingQuota(userId);
        Map<String, Object> data = new HashMap<>();
        data.put("reply", reply);
        data.put("remaining", remaining);
        return Result.success(data);
    }

    @GetMapping("/history")
    public Result<List<AiChat>> getHistory(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        return Result.success(aiChatService.getHistory(userId));
    }

    @DeleteMapping("/clear")
    public Result<Void> clearChat(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        aiChatService.clearChat(userId);
        return Result.success();
    }

    @GetMapping("/quota")
    public Result<Map<String, Integer>> getQuota(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        int remaining = aiChatService.getRemainingQuota(userId);
        Map<String, Integer> data = new HashMap<>();
        data.put("remaining", remaining);
        data.put("total", 50);
        return Result.success(data);
    }

    @GetMapping("/greeting")
    public Result<Map<String, String>> getGreeting(@RequestParam(defaultValue = "warm") String characterType) {
        String greeting = aiChatService.getGreeting(characterType);
        return Result.success(Map.of("greeting", greeting));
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
