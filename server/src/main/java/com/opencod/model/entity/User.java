package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class User {
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String signature;
    private Integer gender;
    private Short birthYear;
    private String city;
    private String province;
    private String ip;
    private String avatarUrl;
    private Integer status;
    private Integer isTemp;
    private Integer expectGender;
    private Integer expectAgeGroup;
    private String expectCity;
    private String tags;
    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;
}
