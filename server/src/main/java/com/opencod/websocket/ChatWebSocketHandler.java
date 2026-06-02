package com.opencod.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencod.model.entity.User;
import com.opencod.service.*;
import com.opencod.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * WebSocket 聊天处理器 - 处理实时聊天消息
 * 
 * 消息类型:
 * - HEARTBEAT: 心跳包，保持连接
 * - TEXT: 文本消息
 * - TYPING: 正在输入状态
 * - MATCH_START: 开始匹配
 * - MATCH_CANCEL: 取消匹配
 * - CHAT_END: 结束聊天
 * - REPORT: 举报用户
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserService userService;

    @Autowired
    private ChatService chatService;

    @Autowired
    private MatchService matchService;

    @Autowired
    private ReportService reportService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    
    // 用户ID -> WebSocket会话 的映射（用于向指定用户发送消息）
    private final Map<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();
    
    // 会话ID -> 用户ID 的反向映射
    private final Map<String, Long> sessionUsers = new ConcurrentHashMap<>();

    /**
     * WebSocket 连接建立时调用
     * 验证 JWT token，建立用户与会话的映射
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        String token = getTokenFromSession(session);
        if (token == null || !jwtUtil.validateToken(token)) {
            try {
                session.close(CloseStatus.NOT_ACCEPTABLE.withReason("Invalid token"));
            } catch (IOException e) {
                e.printStackTrace();
            }
            return;
        }

        Long userId = jwtUtil.getUserIdFromToken(token);
        userSessions.put(userId, session);
        sessionUsers.put(session.getId(), userId);
        redisTemplate.opsForValue().set("user:online:" + userId, "1", 60, TimeUnit.SECONDS);
        redisTemplate.opsForValue().set("user:heartbeat:" + userId, String.valueOf(System.currentTimeMillis()), 45, TimeUnit.SECONDS);
    }

    /**
     * 收到消息时调用 - 根据消息类型分发处理
     */
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        Long userId = sessionUsers.get(session.getId());
        if (userId == null) return;

        JsonNode node = objectMapper.readTree(message.getPayload());
        JsonNode typeNode = node.get("type");
        if (typeNode == null) return;
        String type = typeNode.asText();

        switch (type) {
            case "HEARTBEAT":
                handleHeartbeat(userId);
                break;
            case "TEXT":
                handleTextMessage(userId, node);
                break;
            case "E2EE_PUBLIC_KEY":
            case "E2EE_READY":
            case "TEXT_ENCRYPTED":
                handleE2EEEnvelope(userId, node, type);
                break;
            case "TYPING":
                handleTyping(userId, node);
                break;
            case "MATCH_START":
                handleMatchStart(userId);
                break;
            case "MATCH_CANCEL":
                handleMatchCancel(userId);
                break;
            case "CHAT_END":
                handleChatEnd(userId, node);
                break;
            case "REPORT":
                handleReport(userId, node);
                break;
        }
    }

    /**
     * 连接关闭时调用 - 清理用户状态
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = sessionUsers.remove(session.getId());
        if (userId != null) {
            userSessions.remove(userId);
            handleUserDisconnect(userId);
        }
    }

    /**
     * 处理心跳 - 续期在线状态
     */
    private void handleHeartbeat(Long userId) {
        redisTemplate.expire("user:heartbeat:" + userId, 45, TimeUnit.SECONDS);
        redisTemplate.expire("user:online:" + userId, 60, TimeUnit.SECONDS);
    }

    /**
     * 处理文本消息 - 转发给聊天对象
     */
    private void handleTextMessage(Long userId, JsonNode node) throws Exception {
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr == null) return;

        Long sessionId = Long.parseLong(sessionIdStr);
        Long partnerId = chatService.getPartnerId(sessionId, userId);
        if (partnerId == null) return;

        if (isMessageRateLimited(userId)) {
            sendRateLimitMessage(userId);
            return;
        }

        String content = node.get("content").asText();

        // 转发消息给对方
        sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
            "type", "TEXT",
            "from", userId,
            "content", content,
            "timestamp", System.currentTimeMillis()
        )));
    }

    /**
     * 处理端到端加密信封 - 服务端只校验会话并转发，不解密内容
     */
    private void handleE2EEEnvelope(Long userId, JsonNode node, String type) throws Exception {
        Long sessionId = getActiveSessionId(userId);
        if (sessionId == null || !isEnvelopeForSession(node, sessionId)) return;

        Long partnerId = chatService.getPartnerId(sessionId, userId);
        if (partnerId == null) return;

        if ("TEXT_ENCRYPTED".equals(type) && isMessageRateLimited(userId)) {
            sendRateLimitMessage(userId);
            return;
        }

        sendToUser(partnerId, objectMapper.writeValueAsString(node));
    }

    private Long getActiveSessionId(Long userId) {
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr == null) return null;
        try {
            return Long.parseLong(sessionIdStr);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean isEnvelopeForSession(JsonNode node, Long sessionId) {
        JsonNode sessionIdNode = node.get("sessionId");
        return sessionIdNode != null && sessionId.equals(sessionIdNode.asLong());
    }

    private boolean isMessageRateLimited(Long userId) {
        String rateKey = "user:msg_rate:" + userId;
        Long count = redisTemplate.opsForValue().increment(rateKey);
        if (count != null && count == 1) {
            redisTemplate.expire(rateKey, 1, TimeUnit.SECONDS);
        }
        return count != null && count > 5;
    }

    private void sendRateLimitMessage(Long userId) throws Exception {
        sendToUser(userId, objectMapper.writeValueAsString(Map.of(
            "type", "SYSTEM",
            "content", "消息发送过于频繁"
        )));
    }

    /**
     * 处理正在输入状态 - 转发给聊天对象
     */
    private void handleTyping(Long userId, JsonNode node) throws Exception {
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr == null) return;

        Long sessionId = Long.parseLong(sessionIdStr);
        Long partnerId = chatService.getPartnerId(sessionId, userId);
        if (partnerId == null) return;

        sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
            "type", "TYPING",
            "isTyping", node.get("isTyping").asBoolean()
        )));
    }

    /**
     * 处理开始匹配请求
     */
    private void handleMatchStart(Long userId) throws Exception {
        User user = userService.findById(userId);
        if (user == null) return;

        if (chatService.isUserChatting(userId)) {
            sendToUser(userId, objectMapper.writeValueAsString(Map.of(
                "type", "SYSTEM",
                "content", "你正在聊天中，请先结束当前聊天"
            )));
            return;
        }

        matchService.addToQueue(user);
        sendToUser(userId, objectMapper.writeValueAsString(Map.of(
            "type", "MATCH_START",
            "content", "已进入匹配队列"
        )));
    }

    /**
     * 处理取消匹配请求
     */
    private void handleMatchCancel(Long userId) throws Exception {
        matchService.cancelMatch(userId);
        sendToUser(userId, objectMapper.writeValueAsString(Map.of(
            "type", "MATCH_CANCEL",
            "content", "已取消匹配"
        )));
    }

    /**
     * 处理结束聊天请求
     */
    private void handleChatEnd(Long userId, JsonNode node) throws Exception {
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr == null) return;

        Long sessionId = Long.parseLong(sessionIdStr);
        Long partnerId = chatService.getPartnerId(sessionId, userId);

        chatService.endSession(sessionId, userId, "manual");

        // 通知对方
        if (partnerId != null) {
            sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
                "type", "PARTNER_LEFT",
                "content", "对方已离开聊天"
            )));
        }

        // 通知自己
        sendToUser(userId, objectMapper.writeValueAsString(Map.of(
            "type", "CHAT_ENDED",
            "content", "聊天已结束"
        )));
    }

    /**
     * 处理举报请求
     */
    private void handleReport(Long userId, JsonNode node) throws Exception {
        Long reportedId = node.get("reportedId").asLong();
        Long sessionId = node.get("sessionId").asLong();
        String reason = node.get("reason").asText();

        reportService.createReport(userId, reportedId, sessionId, reason);

        sendToUser(userId, objectMapper.writeValueAsString(Map.of(
            "type", "REPORT_SUCCESS",
            "content", "举报已提交"
        )));
    }

    /**
     * 处理用户断开连接 - 清理状态并通知对方
     */
    private void handleUserDisconnect(Long userId) {
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr != null) {
            Long sessionId = Long.parseLong(sessionIdStr);
            Long partnerId = chatService.getPartnerId(sessionId, userId);

            // 通知对方
            if (partnerId != null) {
                try {
                    sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
                        "type", "PARTNER_LEFT",
                        "content", "对方已离开聊天"
                    )));
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }

            chatService.endSession(sessionId, userId, "disconnect");
        }

        // 清理其他状态
        matchService.cancelMatch(userId);
        redisTemplate.delete("user:online:" + userId);
        redisTemplate.delete("user:heartbeat:" + userId);
    }

    /**
     * 向指定用户发送消息
     * 
     * @param userId 目标用户ID
     * @param message JSON格式的消息内容
     */
    public void sendToUser(Long userId, String message) {
        WebSocketSession session = userSessions.get(userId);
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(message));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    /**
     * 从 WebSocket 会话的 URL 中提取 token
     */
    private String getTokenFromSession(WebSocketSession session) {
        String query = session.getUri().getQuery();
        if (query != null) {
            String[] params = query.split("&");
            for (String param : params) {
                String[] kv = param.split("=");
                if (kv.length == 2 && kv[0].equals("token")) {
                    return kv[1];
                }
            }
        }
        return null;
    }

    /**
     * 获取所有在线用户的会话（用于调试）
     */
    public Map<Long, WebSocketSession> getUserSessions() {
        return userSessions;
    }
}
