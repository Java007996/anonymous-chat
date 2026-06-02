package com.opencod.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencod.service.ChatService;
import com.opencod.websocket.ChatWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

/**
 * 心跳检测调度器 - 检测用户是否断线
 * 
 * 逻辑：
 * 1. 扫描所有在线用户（user:online:*）
 * 2. 检查每个用户的心跳 key 是否存在
 * 3. 如果心跳 key 不存在，说明用户已断线
 */
@Component
public class HeartbeatCheckScheduler {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private ChatService chatService;

    @Autowired
    private ChatWebSocketHandler webSocketHandler;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Scheduled(fixedRate = 5000)
    public void checkHeartbeats() {
        Set<String> onlineKeys = redisTemplate.keys("user:online:*");
        if (onlineKeys == null) return;

        for (String onlineKey : onlineKeys) {
            String userIdStr = onlineKey.split(":")[2];
            Long userId;
            try {
                userId = Long.parseLong(userIdStr);
            } catch (NumberFormatException e) {
                continue;
            }

            // 检查心跳 key 是否存在
            Boolean hasHeartbeat = redisTemplate.hasKey("user:heartbeat:" + userId);
            if (Boolean.FALSE.equals(hasHeartbeat)) {
                handleUserOffline(userId);
            }
        }
    }

    private void handleUserOffline(Long userId) {
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr != null) {
            Long sessionId;
            try {
                sessionId = Long.parseLong(sessionIdStr);
            } catch (NumberFormatException e) {
                redisTemplate.delete("user:chatting:" + userId);
                return;
            }

            Long partnerId = chatService.getPartnerId(sessionId, userId);

            if (partnerId != null) {
                try {
                    webSocketHandler.sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
                        "type", "PARTNER_LEFT",
                        "content", "对方已离开聊天"
                    )));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            chatService.endSession(sessionId, userId, "heartbeat_timeout");
        }

        redisTemplate.delete("user:online:" + userId);
        redisTemplate.delete("user:heartbeat:" + userId);
    }
}
