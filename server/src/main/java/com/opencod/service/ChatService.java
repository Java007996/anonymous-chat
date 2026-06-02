package com.opencod.service;

import com.opencod.mapper.ChatSessionMapper;
import com.opencod.model.entity.ChatSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 聊天会话服务 - 管理用户的聊天会话
 * 
 * Redis 键结构:
 * - user:chatting:{userId} -> sessionId（用户正在参与的会话ID）
 * - chat:session:{sessionId} -> Hash{userA, userB, startTime}（会话详情）
 */
@Service
public class ChatService {

    @Autowired
    private ChatSessionMapper chatSessionMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 创建新的聊天会话
     * 
     * @param userAId 用户A的ID
     * @param userBId 用户B的ID
     * @return 会话ID
     */
    public Long createSession(Long userAId, Long userBId) {
        // 创建数据库记录
        ChatSession session = new ChatSession();
        session.setUserAId(userAId);
        session.setUserBId(userBId);
        session.setStartedAt(LocalDateTime.now());
        chatSessionMapper.insert(session);

        // 在 Redis 中记录用户正在聊天的状态
        redisTemplate.opsForValue().set("user:chatting:" + userAId, session.getId().toString());
        redisTemplate.opsForValue().set("user:chatting:" + userBId, session.getId().toString());

        // 存储会话详情（用于快速查询会话信息）
        Map<String, String> sessionInfo = new HashMap<>();
        sessionInfo.put("userA", userAId.toString());
        sessionInfo.put("userB", userBId.toString());
        sessionInfo.put("startTime", String.valueOf(System.currentTimeMillis()));
        redisTemplate.opsForHash().putAll("chat:session:" + session.getId(), sessionInfo);

        return session.getId();
    }

    /**
     * 结束聊天会话
     * 
     * @param sessionId 会话ID
     * @param userId 结束会话的用户ID
     * @param reason 结束原因（manual/dismatch/report）
     */
    public void endSession(Long sessionId, Long userId, String reason) {
        ChatSession session = chatSessionMapper.findById(sessionId);
        if (session == null) return;

        // 更新数据库记录
        chatSessionMapper.endSession(sessionId, reason, LocalDateTime.now());

        // 清理双方的 Redis 状态
        redisTemplate.delete("user:chatting:" + session.getUserAId());
        redisTemplate.delete("user:chatting:" + session.getUserBId());
        redisTemplate.delete("chat:session:" + sessionId);
    }

    /**
     * 获取会话信息
     */
    public ChatSession getSession(Long sessionId) {
        return chatSessionMapper.findById(sessionId);
    }

    /**
     * 获取会话中对方的用户ID
     * 
     * @param sessionId 会话ID
     * @param userId 当前用户ID
     * @return 对方用户ID，如果会话不存在返回 null
     */
    public Long getPartnerId(Long sessionId, Long userId) {
        ChatSession session = chatSessionMapper.findById(sessionId);
        if (session == null) return null;
        return session.getUserAId().equals(userId) ? session.getUserBId() : session.getUserAId();
    }

    /**
     * 获取用户当前的会话ID
     * 
     * @param userId 用户ID
     * @return 会话ID字符串，未在聊天中返回 null
     */
    public String getSessionIdForUser(Long userId) {
        return (String) redisTemplate.opsForValue().get("user:chatting:" + userId);
    }

    /**
     * 检查用户是否正在聊天中
     */
    public boolean isUserChatting(Long userId) {
        return redisTemplate.hasKey("user:chatting:" + userId);
    }

    /**
     * 获取会话详情（从 Redis）
     */
    public Map<Object, Object> getSessionInfo(Long sessionId) {
        Map<Object, Object> entries = redisTemplate.opsForHash().entries("chat:session:" + sessionId);
        if (entries.isEmpty()) return null;
        return new HashMap<>(entries);
    }
}
