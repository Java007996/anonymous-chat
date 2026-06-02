package com.opencod.service;

import cn.hutool.http.HttpUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class IpLocationService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public Map<String, String> getLocation(String ip) {
        if (ip == null || ip.isEmpty() || ip.equals("127.0.0.1") || ip.equals("0:0:0:0:0:0:0:1")) {
            Map<String, String> result = new HashMap<>();
            result.put("city", "未知");
            result.put("province", "未知");
            return result;
        }

        String cacheKey = "ip:location:" + ip;
        String cached = (String) redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            try {
                return objectMapper.readValue(cached, Map.class);
            } catch (Exception e) {
                redisTemplate.delete(cacheKey);
            }
        }

        try {
            String url = "http://ip-api.com/json/" + ip + "?lang=zh-CN";
            String response = HttpUtil.get(url, 3000);
            JsonNode node = objectMapper.readTree(response);

            Map<String, String> result = new HashMap<>();
            result.put("city", node.has("city") ? node.get("city").asText() : "未知");
            result.put("province", node.has("regionName") ? node.get("regionName").asText() : "未知");

            redisTemplate.opsForValue().set(cacheKey, objectMapper.writeValueAsString(result), 24, TimeUnit.HOURS);
            return result;
        } catch (Exception e) {
            Map<String, String> result = new HashMap<>();
            result.put("city", "未知");
            result.put("province", "未知");
            return result;
        }
    }
}
