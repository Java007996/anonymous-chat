package com.opencod.model.vo;

import com.opencod.model.entity.User;
import com.opencod.service.UserService;
import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String nickname;
    private String signature;
    private Integer gender;
    private Integer ageGroup;
    private String ageGroupText;
    private String city;
    private String province;
    private String avatarUrl;
    private Integer expectGender;
    private Integer expectAgeGroup;
    private String expectAgeGroupText;
    private String expectCity;
    private String tags;
    private Boolean isVip;
    private Long vipDaysRemaining;

    public UserVO(User user) {
        this(user, false, 0L);
    }

    public UserVO(User user, boolean isVip, long vipDaysRemaining) {
        this.id = user.getId();
        this.nickname = user.getNickname();
        this.signature = user.getSignature();
        this.gender = user.getGender();
        this.city = user.getCity();
        this.province = user.getProvince();
        this.avatarUrl = user.getAvatarUrl();
        this.expectGender = user.getExpectGender();
        this.expectAgeGroup = user.getExpectAgeGroup();
        this.expectCity = user.getExpectCity();
        this.tags = user.getTags();
        this.isVip = isVip;
        this.vipDaysRemaining = vipDaysRemaining;

        UserService service = new UserService();
        this.ageGroup = service.getAgeGroupIndex(user.getBirthYear());
        this.ageGroupText = service.getAgeGroupText(user.getBirthYear());
        this.expectAgeGroupText = user.getExpectAgeGroup() != null && user.getExpectAgeGroup() >= 0
                ? service.getAgeGroupTextByIndex(user.getExpectAgeGroup()) : "不限";
    }
}
