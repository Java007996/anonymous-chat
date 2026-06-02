package com.opencod.model.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class Post {
    private Long id;
    private Long userId;
    private String nickname;
    private String content;
    private String tag;
    private Integer likeCount;
    private Integer replyCount;
    private LocalDateTime createdAt;
}
