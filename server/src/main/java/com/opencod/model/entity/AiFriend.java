package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class AiFriend {
    private Long id;
    private Long userId;
    private String characterType;
    private String friendName;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
