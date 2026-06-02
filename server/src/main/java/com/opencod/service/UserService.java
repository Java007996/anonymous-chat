package com.opencod.service;

import com.opencod.mapper.UserMapper;
import com.opencod.model.entity.User;
import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Random random = new Random();

    private static final String[] NICKNAME_ADJECTIVES = {"匿名", "神秘", "快乐", "温柔", "可爱"};
    private static final String[] NICKNAME_ANIMALS = {"熊猫", "兔子", "猫咪", "狐狸", "小鹿", "企鹅", "仓鼠", "柴犬"};

    public User register(String username, String password, String nickname, Integer gender, Short birthYear) {
        if (userMapper.findByUsername(username) != null) {
            throw new RuntimeException("用户名已存在");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname);
        user.setGender(gender);
        user.setBirthYear(birthYear);
        // 1：男，0：女
        user.setAvatarUrl("/avatars/" + gender + ".jpg");
        user.setIsTemp(0);
        user.setStatus(0);
        user.setExpectGender(2);

        userMapper.insert(user);
        return user;
    }

    public User login(String username, String password, String ip) {
        User user = userMapper.findByUsername(username);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        if (user.getStatus() == 1) {
            throw new RuntimeException("账号已被封禁");
        }

        user.setIp(ip);
        user.setLastLoginAt(LocalDateTime.now());
        locateIpAndUpdateUser(user);
        userMapper.update(user);

        return user;
    }

    public User quickEntry() {
        String tmpUsername = "tmp_" + System.currentTimeMillis() + "_" + generateRandomString(6);
        String adjective = NICKNAME_ADJECTIVES[random.nextInt(NICKNAME_ADJECTIVES.length)];
        String animal = NICKNAME_ANIMALS[random.nextInt(NICKNAME_ANIMALS.length)];
        String nickname = adjective + animal + "#" + (random.nextInt(9000) + 1000);

        User user = new User();
        user.setUsername(tmpUsername);
        user.setPassword("");
        user.setNickname(nickname);
        user.setGender(random.nextInt(2));
        user.setBirthYear((short) (1990 + random.nextInt(15)));
        user.setAvatarUrl("/avatars/" + user.getGender() + ".jpg");
        user.setIsTemp(1);
        user.setStatus(0);
        user.setExpectGender(2);

        userMapper.insert(user);
        return user;
    }

    public void upgradeToFormal(Long userId, String username, String password) {
        User user = userMapper.findById(userId);
        if (user == null || user.getIsTemp() != 1) {
            throw new RuntimeException("无效的升级请求");
        }
        if (userMapper.findByUsername(username) != null) {
            throw new RuntimeException("用户名已存在");
        }

        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setIsTemp(0);
        userMapper.update(user);
    }

    public User findById(Long id) {
        return userMapper.findById(id);
    }

    public User updateProfile(Long userId, String nickname, String signature, Integer expectGender, Integer expectAgeGroup, String expectCity, String tags) {
        User user = userMapper.findById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        if (nickname != null) user.setNickname(nickname);
        if (signature != null) user.setSignature(signature);
        if (expectGender != null) user.setExpectGender(expectGender);
        if (expectAgeGroup != null) user.setExpectAgeGroup(expectAgeGroup);
        if (expectCity != null) user.setExpectCity(expectCity);
        if (tags != null) user.setTags(tags);

        userMapper.update(user);
        return user;
    }

    private void locateIpAndUpdateUser(User user) {
        String ip = user.getIp();
        if (ip == null || ip.isEmpty() || ip.equals("127.0.0.1") || ip.equals("0:0:0:0:0:0:0:1")) {
            user.setCity("未知");
            user.setProvince("未知");
            return;
        }

        String cached = (String) redisTemplate.opsForValue().get("ip:location:" + ip);
        if (cached != null) {
            try {
                JsonNode node = objectMapper.readTree(cached);
                user.setCity(node.get("city").asText());
                user.setProvince(node.get("province").asText());
                return;
            } catch (Exception e) {
                // cache invalid
            }
        }

        try {
            String url = "http://ip-api.com/json/" + ip + "?lang=zh-CN";
            String result = HttpUtil.get(url, 3000);
            JsonNode node = objectMapper.readTree(result);

            if ("success".equals(node.get("status").asText())) {
                String city = node.get("city").asText();
                String province = node.get("regionName").asText();
                user.setCity(city);
                user.setProvince(province);

                Map<String, String> location = new HashMap<>();
                location.put("city", city);
                location.put("province", province);
                redisTemplate.opsForValue().set("ip:location:" + ip, objectMapper.writeValueAsString(location), 24, TimeUnit.HOURS);
            }
        } catch (Exception e) {
            user.setCity("未知");
            user.setProvince("未知");
        }
    }

    private String generateRandomString(int length) {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < length; i++) {
            sb.append(chars.charAt(random.nextInt(chars.length())));
        }
        return sb.toString();
    }

    public int getAgeGroupIndex(int birthYear) {
        if (birthYear >= 2000) return 0;
        if (birthYear >= 1995) return 1;
        if (birthYear >= 1990) return 2;
        if (birthYear >= 1985) return 3;
        return 4;
    }

    public String getAgeGroupText(int birthYear) {
        if (birthYear >= 2000) return "00后";
        if (birthYear >= 1995) return "95后";
        if (birthYear >= 1990) return "90后";
        if (birthYear >= 1985) return "85后";
        return "80后及更早";
    }

    public String getAgeGroupTextByIndex(int index) {
        String[] texts = {"00后", "95后", "90后", "85后", "80后及更早"};
        if (index >= 0 && index < texts.length) {
            return texts[index];
        }
        return "未知";
    }
}
