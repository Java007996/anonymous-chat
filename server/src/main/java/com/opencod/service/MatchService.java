package com.opencod.service;

import com.opencod.model.entity.ChatSession;
import com.opencod.model.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * 匹配服务 - 实现用户匹配的核心逻辑
 * 
 * 匹配队列使用 Redis Sorted Set 存储，score 为入队时间戳
 * 队列格式: {userId}:{gender}:{city}:{province}:{ageGroup}:{enqueueTime}
 * 
 * 匹配优先级: 期望性别 > 城市 > 年龄段 > 兴趣标签
 * 匹配策略: 渐进放宽（从严格到宽松，根据等待时间调整）
 */
@Service
public class MatchService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private UserService userService;

    @Autowired
    private ChatService chatService;

    @Autowired
    private VipService vipService;

    // 匹配队列常量，按期望匹配的性别分组
    private static final String[] QUEUES = {
        "match:queue:want_male",    // 想匹配男性的用户
        "match:queue:want_female",  // 想匹配女性的用户"
        "match:queue:want_any"      // 不限性别的用户
    };

    /**
     * 将用户添加到匹配队列
     * 
     * @param user 用户实体
     * @throws RuntimeException 如果用户正在聊天中或已在队列中
     */
    public void addToQueue(User user) {
        Long userId = user.getId();

        // 检查用户是否正在聊天中（通过检查 Redis 中的 session 状态）
        String sessionIdStr = chatService.getSessionIdForUser(userId);
        if (sessionIdStr != null) {
            try {
                Long sessionId = Long.parseLong(sessionIdStr);
                ChatSession session = chatService.getSession(sessionId);
                // 只有当 session 存在且未结束时才阻止匹配
                if (session != null && session.getEndedAt() == null) {
                    throw new RuntimeException("你正在聊天中，请先结束当前聊天");
                }
                // 清理残留的 Redis 键（上一次会话可能未正常结束）
                redisTemplate.delete("user:chatting:" + userId);
            } catch (NumberFormatException e) {
                redisTemplate.delete("user:chatting:" + userId);
            }
        }

        // 根据用户的期望性别选择队列
        String memberKey = getQueueKey(user.getExpectGender());
        String memberValue = buildMemberValue(user);

        // 检查用户是否已在队列中（防止重复入队）
        for (String queue : QUEUES) {
            Set<Object> existingMembers = redisTemplate.opsForZSet().range(queue, 0, -1);
            if (existingMembers != null) {
                for (Object m : existingMembers) {
                    String mStr = (String) m;
                    if (mStr.startsWith(userId.toString() + ":")) {
                        throw new RuntimeException("正在匹配中，请勿重复操作");
                    }
                }
            }
        }

        // 添加到队列，score 为当前时间戳
        redisTemplate.opsForZSet().add(memberKey, memberValue, System.currentTimeMillis());
        redisTemplate.opsForValue().set("user:matching:" + userId, memberKey);
    }

    /**
     * 取消匹配
     * 
     * @param userId 用户ID
     */
    public void cancelMatch(Long userId) {
        // 从所有队列中查找并移除该用户
        for (String queue : QUEUES) {
            Set<Object> members = redisTemplate.opsForZSet().range(queue, 0, -1);
            if (members != null) {
                for (Object member : members) {
                    String memberStr = (String) member;
                    if (memberStr.startsWith(userId.toString() + ":")) {
                        redisTemplate.opsForZSet().remove(queue, memberStr);
                        break;
                    }
                }
            }
        }
        // 清理相关的 Redis 键
        redisTemplate.delete("user:matching:" + userId);
        redisTemplate.delete("user:chatting:" + userId);
    }

    /**
     * 尝试为用户匹配聊天对象
     * 
     * @param userA 当前用户
     * @param waitTime 已等待时间（秒）
     * @return 匹配结果 Map，包含 sessionId 和 partnerId；未匹配返回 null
     */
    public Map<String, Object> tryMatch(User userA, long waitTime) {
        // 获取用户 A 的信息
        Long userId = userA.getId();
        int genderA = userA.getGender();
        int expectGenderA = userA.getExpectGender();
        int expectAgeGroupA = userA.getExpectAgeGroup() != null ? userA.getExpectAgeGroup() : -1;
        String expectCityA = userA.getExpectCity() != null ? userA.getExpectCity() : "";

        // 非VIP用户忽略期望条件
        boolean isVip = vipService.isVip(userA.getId());
        if (!isVip) {
            expectAgeGroupA = -1;
            expectCityA = "";
        }
        String cityA = userA.getCity() != null ? userA.getCity() : "";
        String provinceA = userA.getProvince() != null ? userA.getProvince() : "";
        int ageGroupA = userService.getAgeGroupIndex(userA.getBirthYear());

        // 获取用户 A 举报过的用户列表（屏蔽列表）
        Set<Object> blockedUsers = redisTemplate.opsForSet().members("user:blocked:" + userId);
        Set<Long> blockedIds = new HashSet<>();
        if (blockedUsers != null) {
            for (Object obj : blockedUsers) {
                blockedIds.add(Long.parseLong(obj.toString()));
            }
        }

        // 根据用户 A 的期望性别，选择要搜索的队列
        String[] targetQueues = getTargetQueues(expectGenderA);
        Set<String> userATags = parseTags(userA.getTags());

        // 遍历目标队列中的所有候选人
        for (String queue : targetQueues) {
            Set<Object> candidates = redisTemplate.opsForZSet().range(queue, 0, -1);
            if (candidates == null) continue;

            for (Object candidate : candidates) {
                String candidateStr = (String) candidate;
                String[] parts = candidateStr.split(":");
                if (parts.length < 6) continue;

                // 解析候选人信息
                Long userIdB = Long.parseLong(parts[0]);
                if (userIdB.equals(userId)) continue;  // 跳过自己
                if (blockedIds.contains(userIdB)) continue;  // 跳过被举报的用户

                int genderB = Integer.parseInt(parts[1]);
                String cityB = parts[2];
                String provinceB = parts[3];
                int ageGroupB = Integer.parseInt(parts[4]);

                // 获取候选人详细信息
                User userB = userService.findById(userIdB);
                if (userB == null || userB.getStatus() == 1) continue;  // 用户不存在或被封禁

                // 检查双向性别匹配
                int expectGenderB = userB.getExpectGender();
                if (!isGenderMatch(genderA, expectGenderB) || !isGenderMatch(genderB, expectGenderA)) continue;

                // 检查双方的期望年龄段和期望城市
                int expectAgeGroupB = userB.getExpectAgeGroup() != null ? userB.getExpectAgeGroup() : -1;
                String expectCityB = userB.getExpectCity() != null ? userB.getExpectCity() : "";

                boolean cityMatch = cityA.equals(cityB);
                boolean ageGroupMatch = Math.abs(ageGroupA - ageGroupB) <= 0;

                // 如果 A 设置了期望年龄段，检查 B 是否符合
                if (expectAgeGroupA >= 0 && ageGroupB != expectAgeGroupA) continue;
                // 如果 B 设置了期望年龄段，检查 A 是否符合
                if (expectAgeGroupB >= 0 && ageGroupA != expectAgeGroupB) continue;

                // 如果 A 设置了期望城市，检查 B 是否符合
                if (!expectCityA.isEmpty() && !cityB.equals(expectCityA)) continue;
                // 如果 B 设置了期望城市，检查 A 是否符合
                if (!expectCityB.isEmpty() && !cityA.equals(expectCityB)) continue;

                // 渐进放宽匹配策略
                boolean matched = false;
                Set<String> userBTags = parseTags(userB.getTags());

                if (waitTime < 5) {
                    // 第1轮（0-5秒）：同城市 + 同年龄段 + 有共同标签
                    if (cityMatch && ageGroupMatch) {
                        matched = !Collections.disjoint(userATags, userBTags) 
                                  || userATags.isEmpty() 
                                  || userBTags.isEmpty();
                    }
                } else if (waitTime < 10) {
                    // 第2轮（5-10秒）：同城市 + 年龄段相邻±1
                    if (cityMatch && Math.abs(ageGroupA - ageGroupB) <= 1) {
                        matched = true;
                    }
                } else if (waitTime < 15) {
                    // 第3轮（10-15秒）：同省
                    if (provinceA.equals(provinceB)) {
                        matched = true;
                    }
                } else {
                    // 第4轮（15秒以上）：仅要求双向性别匹配
                    matched = true;
                }

                // 匹配成功，创建会话
                if (matched) {
                    removeFromQueue(userId, getQueueKey(expectGenderA));
                    removeFromQueue(userIdB, queue);
                    Long sessionId = chatService.createSession(userId, userIdB);
                    Map<String, Object> result = new HashMap<>();
                    result.put("sessionId", sessionId);
                    result.put("partnerId", userIdB);
                    return result;
                }
            }
        }

        return null;  // 未找到匹配
    }

    /**
     * 检查性别是否匹配
     * 
     * @param gender 实际性别
     * @param expectGender 期望性别（0:女 1:男 2:不限）
     * @return 是否匹配
     */
    private boolean isGenderMatch(int gender, int expectGender) {
        if (expectGender == 2) return true;  // 不限性别
        return gender == expectGender;
    }

    /**
     * 根据期望性别获取要搜索的队列
     */
    private String[] getTargetQueues(int expectGender) {
        if (expectGender == 1) return new String[]{"match:queue:want_male", "match:queue:want_any"};
        if (expectGender == 0) return new String[]{"match:queue:want_female", "match:queue:want_any"};
        return QUEUES;  // 不限性别，搜索所有队列
    }

    /**
     * 根据期望性别获取用户应该加入的队列
     */
    private String getQueueKey(int expectGender) {
        if (expectGender == 1) return "match:queue:want_male";
        if (expectGender == 0) return "match:queue:want_female";
        return "match:queue:want_any";
    }

    /**
     * 构建队列成员值
     * 格式: {userId}:{gender}:{city}:{province}:{ageGroup}:{enqueueTime}
     */
    private String buildMemberValue(User user) {
        String city = user.getCity() != null ? user.getCity() : "";
        String province = user.getProvince() != null ? user.getProvince() : "";
        return user.getId() + ":" + user.getGender() + ":" + city + ":" + province + ":" 
               + userService.getAgeGroupIndex(user.getBirthYear()) + ":" + System.currentTimeMillis();
    }

    /**
     * 从指定队列中移除用户
     */
    private void removeFromQueue(Long userId, String queue) {
        Set<Object> members = redisTemplate.opsForZSet().range(queue, 0, -1);
        if (members != null) {
            for (Object member : members) {
                String memberStr = (String) member;
                if (memberStr.startsWith(userId.toString() + ":")) {
                    redisTemplate.opsForZSet().remove(queue, memberStr);
                    break;
                }
            }
        }
        redisTemplate.delete("user:matching:" + userId);
    }

    /**
     * 解析兴趣标签字符串
     */
    private Set<String> parseTags(String tags) {
        if (tags == null || tags.isEmpty()) return new HashSet<>();
        return new HashSet<>(Arrays.asList(tags.split(",")));
    }

    /**
     * 暗号匹配 - 两人输入相同暗号即可匹配
     * 
     * @param userId 用户ID
     * @param secret 暗号
     * @return 匹配成功返回 sessionId，未匹配成功返回 null（已加入等待队列）
     */
    public Map<String, Object> secretMatch(Long userId, String secret) {
        // 检查用户是否正在聊天中
        if (chatService.isUserChatting(userId)) {
            throw new RuntimeException("你正在聊天中，请先结束当前聊天");
        }

        // 使用 SETNX 原子操作避免竞态条件
        String secretKey = "match:secret:" + secret;
        Boolean added = redisTemplate.opsForValue().setIfAbsent(secretKey, userId.toString(), 60, TimeUnit.SECONDS);

        if (Boolean.TRUE.equals(added)) {
            // 成功加入等待队列
            return null;
        }

        // 队列中已有人等待，尝试匹配
        Object waitingUserIdObj = redisTemplate.opsForValue().get(secretKey);
        if (waitingUserIdObj == null) {
            // 对方已被其他线程匹配，重新加入
            redisTemplate.opsForValue().set(secretKey, userId.toString(), 60, TimeUnit.SECONDS);
            return null;
        }

        Long partnerId = Long.parseLong(waitingUserIdObj.toString());

        // 不能和自己匹配
        if (partnerId.equals(userId)) {
            throw new RuntimeException("不能和自己匹配");
        }

        // 检查对方是否还在聊天中
        if (chatService.isUserChatting(partnerId)) {
            redisTemplate.delete(secretKey);
            redisTemplate.opsForValue().set(secretKey, userId.toString(), 60, TimeUnit.SECONDS);
            return null;
        }

        // 使用 delete 原子性清除 key，确保只有一个线程能匹配成功
        Boolean deleted = redisTemplate.delete(secretKey);
        if (!Boolean.TRUE.equals(deleted)) {
            // 已被其他线程清除，重新加入
            redisTemplate.opsForValue().set(secretKey, userId.toString(), 60, TimeUnit.SECONDS);
            return null;
        }

        // 创建会话
        Long sessionId = chatService.createSession(userId, partnerId);
        Map<String, Object> result = new HashMap<>();
        result.put("sessionId", sessionId);
        result.put("partnerId", partnerId);
        return result;
    }

    /**
     * 取消暗号匹配
     */
    public void cancelSecretMatch(Long userId, String secret) {
        String secretKey = "match:secret:" + secret;
        Object waitingUserId = redisTemplate.opsForValue().get(secretKey);
        if (waitingUserId != null && waitingUserId.toString().equals(userId.toString())) {
            redisTemplate.delete(secretKey);
        }
    }
}
