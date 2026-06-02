package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ChatSession {
    private Long id;
    private Long userAId;
    private Long userBId;
    private LocalDateTime startedAt;
    private LocalDateTime endedAt;
    private String endReason;
}
