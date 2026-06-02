package com.opencod.service;

import com.opencod.mapper.ReportMapper;
import com.opencod.mapper.UserMapper;
import com.opencod.model.entity.Report;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class ReportService {

    @Autowired
    private ReportMapper reportMapper;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    public void createReport(Long reporterId, Long reportedId, Long sessionId, String reason) {
        Report report = new Report();
        report.setReporterId(reporterId);
        report.setReportedId(reportedId);
        report.setSessionId(sessionId);
        report.setReason(reason);
        report.setStatus(0);
        reportMapper.insert(report);

        redisTemplate.opsForSet().add("user:blocked:" + reporterId, reportedId.toString());
        redisTemplate.expire("user:blocked:" + reporterId, 365, TimeUnit.DAYS);

        int distinctReporters = reportMapper.countDistinctReporters(reportedId, 24);
        if (distinctReporters >= 3) {
            userMapper.updateStatus(reportedId, 1);
            redisTemplate.opsForValue().set("user:banned:" + reportedId, "true", 24, TimeUnit.HOURS);
        }
    }

    public boolean isUserBanned(Long userId) {
        return redisTemplate.hasKey("user:banned:" + userId);
    }
}
