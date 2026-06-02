package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiChat {
    private Long id;
    private Long userId;
    private String content;
    private String role;
    private LocalDateTime createdAt;
}
