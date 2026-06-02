package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Report {
    private Long id;
    private Long reporterId;
    private Long reportedId;
    private Long sessionId;
    private String reason;
    private Integer status;
    private LocalDateTime createdAt;
}
