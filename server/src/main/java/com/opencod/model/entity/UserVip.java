package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class UserVip {
    private Long id;
    private Long userId;
    private LocalDateTime expireAt;
    private LocalDateTime createdAt;
}
