package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class PostReply {
    private Long id;
    private Long postId;
    private Long userId;
    private String nickname;
    private String content;
    private LocalDateTime createdAt;
}
