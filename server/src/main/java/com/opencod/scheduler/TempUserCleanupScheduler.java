package com.opencod.scheduler;

import com.opencod.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class TempUserCleanupScheduler {

    @Autowired
    private UserMapper userMapper;

    @Scheduled(fixedRate = 3600000)
    public void cleanupTempUsers() {
        userMapper.deleteTempUsers(24);
    }
}
