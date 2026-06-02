package com.opencod.service;

import com.opencod.mapper.VipMapper;
import com.opencod.model.entity.UserVip;
import com.opencod.model.entity.VipPackage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * VIP服务 - 管理用户VIP状态
 */
@Service
public class VipService {

    @Autowired
    private VipMapper vipMapper;

    /**
     * 检查用户是否是VIP
     * @param userId 用户ID
     * @return true=VIP, false=普通用户
     */
    public boolean isVip(Long userId) {
        UserVip userVip = vipMapper.findByUserId(userId);
        return userVip != null && userVip.getExpireAt().isAfter(LocalDateTime.now());
    }

    /**
     * 获取VIP剩余天数
     * @param userId 用户ID
     * @return 剩余天数，非VIP返回0
     */
    public long getVipDaysRemaining(Long userId) {
        UserVip userVip = vipMapper.findByUserId(userId);
        if (userVip == null) return 0;
        long days = ChronoUnit.DAYS.between(LocalDateTime.now(), userVip.getExpireAt());
        return Math.max(0, days);
    }

    /**
     * 获取所有VIP套餐
     */
    public List<VipPackage> getPackages() {
        return vipMapper.findAllPackages();
    }

    /**
     * 测试用：手动开通VIP
     * @param userId 用户ID
     * @param days 开通天数
     */
    public void openVip(Long userId, int days) {
        UserVip userVip = vipMapper.findByUserId(userId);
        LocalDateTime newExpire;

        if (userVip != null && userVip.getExpireAt().isAfter(LocalDateTime.now())) {
            // 已有VIP，在原基础上续期
            newExpire = userVip.getExpireAt().plusDays(days);
            vipMapper.updateExpireAt(userId, newExpire);
        } else {
            // 新开通VIP
            newExpire = LocalDateTime.now().plusDays(days);
            userVip = new UserVip();
            userVip.setUserId(userId);
            userVip.setExpireAt(newExpire);
            vipMapper.insert(userVip);
        }
    }
}
