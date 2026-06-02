package com.opencod.controller;

import com.opencod.mapper.TagMapper;
import com.opencod.model.dto.Result;
import com.opencod.model.entity.Tag;
import com.opencod.model.entity.User;
import com.opencod.model.entity.VipPackage;
import com.opencod.model.vo.UserVO;
import com.opencod.service.AuthService;
import com.opencod.service.UserService;
import com.opencod.service.VipService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthService authService;

    @Autowired
    private VipService vipService;

    @Autowired
    private TagMapper tagMapper;

    @GetMapping("/profile")
    public Result<UserVO> getProfile(HttpServletRequest request) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        User user = userService.findById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        boolean isVip = vipService.isVip(userId);
        long daysRemaining = vipService.getVipDaysRemaining(userId);
        return Result.success(new UserVO(user, isVip, daysRemaining));
    }

    @PutMapping("/profile")
    public Result<UserVO> updateProfile(@RequestBody Map<String, Object> request, HttpServletRequest httpRequest) {
        Long userId = getUserIdFromRequest(httpRequest);
        if (userId == null) return Result.error(401, "未登录");
        String nickname = (String) request.get("nickname");
        String signature = (String) request.get("signature");
        Integer expectGender = (Integer) request.get("expectGender");
        Integer expectAgeGroup = (Integer) request.get("expectAgeGroup");
        String expectCity = (String) request.get("expectCity");
        String tags = (String) request.get("tags");

        User user = userService.updateProfile(userId, nickname, signature, expectGender, expectAgeGroup, expectCity, tags);
        boolean isVip = vipService.isVip(userId);
        long daysRemaining = vipService.getVipDaysRemaining(userId);
        return Result.success(new UserVO(user, isVip, daysRemaining));
    }

    @GetMapping("/vip/packages")
    public Result<List<VipPackage>> getVipPackages() {
        return Result.success(vipService.getPackages());
    }

    @PostMapping("/vip/open-test")
    public Result<Void> openVipTest(HttpServletRequest request, @RequestBody Map<String, Object> body) {
        Long userId = getUserIdFromRequest(request);
        if (userId == null) return Result.error(401, "未登录");
        Object daysObj = body.get("days");
        if (daysObj == null) return Result.error("days参数不能为空");
        int days;
        try {
            days = Integer.parseInt(daysObj.toString());
        } catch (NumberFormatException e) {
            return Result.error("days参数格式错误");
        }
        vipService.openVip(userId, days);
        return Result.success();
    }

    /**
     * 获取所有兴趣标签
     */
    @GetMapping("/tags")
    public Result<List<Tag>> getTags() {
        return Result.success(tagMapper.findAll());
    }

    private Long getUserIdFromRequest(HttpServletRequest request) {
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
            return authService.getUserIdFromToken(token);
        }
        return null;
    }
}
