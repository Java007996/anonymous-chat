package com.opencod.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.opencod.model.entity.User;
import com.opencod.service.MatchService;
import com.opencod.service.UserService;
import com.opencod.websocket.ChatWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

/**
 * 匹配调度器 - 定时执行匹配任务
 * 
 * 职责：
 * 1. 每秒扫描匹配队列
 * 2. 为等待中的用户寻找匹配对象
 * 3. 匹配成功后通过 WebSocket 通知双方
 * 4. 匹配超时后发送提示消息
 * 
 * 匹配策略（渐进放宽）：
 * - 0-5秒：同城市 + 同年龄段 + 共同标签
 * - 5-10秒：同城市 + 年龄段相邻
 * - 10-15秒：同省
 * - 15秒以上：仅要求性别匹配
 */
@Component
public class MatchScheduler {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private MatchService matchService;

    @Autowired
    private UserService userService;

    @Autowired
    private ChatWebSocketHandler webSocketHandler;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String[] QUEUES = {"match:queue:want_male", "match:queue:want_female", "match:queue:want_any"};

    /**
     * 每秒执行一次匹配任务
     */
    @Scheduled(fixedRate = 1000)
    public void processMatching() {
        // 遍历所有匹配队列
        for (String queue : QUEUES) {
            Set<Object> members = redisTemplate.opsForZSet().range(queue, 0, -1);
            if (members == null) continue;

            for (Object member : members) {
                String memberStr = (String) member;
                String[] parts = memberStr.split(":");
                if (parts.length < 6) continue;

                // 解析用户信息
                Long userId = Long.parseLong(parts[0]);
                User user = userService.findById(userId);
                
                // 用户不存在或被封禁，移出队列
                if (user == null || user.getStatus() == 1) {
                    redisTemplate.opsForZSet().remove(queue, memberStr);
                    continue;
                }

                try {
                    // 计算等待时间
                    long enqueueTime = Long.parseLong(parts[5]);
                    long waitTime = (System.currentTimeMillis() - enqueueTime) / 1000;
                    
                    // 尝试匹配
                    Map<String, Object> result = matchService.tryMatch(user, waitTime);
                    
                    if (result != null) {
                        // 匹配成功，通知双方
                        Long partnerId = (Long) result.get("partnerId");

                        // 构建对方信息
                        User partner = userService.findById(partnerId);
                        Map<String, Object> partnerInfo = Map.of(
                            "nickname", partner.getNickname(),
                            "signature", partner.getSignature() != null ? partner.getSignature() : "",
                            "gender", partner.getGender(),
                            "ageGroup", userService.getAgeGroupText(partner.getBirthYear()),
                            "city", partner.getCity() != null ? partner.getCity() : "未知"
                        );

                        // 通知用户 A
                        webSocketHandler.sendToUser(userId, objectMapper.writeValueAsString(Map.of(
                            "type", "MATCHED",
                            "partner", partnerInfo,
                            "sessionId", result.get("sessionId")
                        )));

                        // 构建当前用户信息
                        User userA = userService.findById(userId);
                        Map<String, Object> userAInfo = Map.of(
                            "nickname", userA.getNickname(),
                            "signature", userA.getSignature() != null ? userA.getSignature() : "",
                            "gender", userA.getGender(),
                            "ageGroup", userService.getAgeGroupText(userA.getBirthYear()),
                            "city", userA.getCity() != null ? userA.getCity() : "未知"
                        );

                        // 通知用户 B
                        webSocketHandler.sendToUser(partnerId, objectMapper.writeValueAsString(Map.of(
                            "type", "MATCHED",
                            "partner", userAInfo,
                            "sessionId", result.get("sessionId")
                        )));

                        // 清理匹配状态
                        redisTemplate.delete("user:matching:" + userId);
                        redisTemplate.delete("user:matching:" + partnerId);
                    } else {
                        // 匹配失败，超过60秒发送超时提示
                        if (waitTime > 60 && waitTime % 60 < 2) {
                            try {
                                webSocketHandler.sendToUser(userId, objectMapper.writeValueAsString(Map.of(
                                    "type", "MATCH_TIMEOUT",
                                    "content", "暂未找到合适的匹配，可继续等待或调整偏好"
                                )));
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
    }
}
