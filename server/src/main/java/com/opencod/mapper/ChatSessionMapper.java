package com.opencod.mapper;

import com.opencod.model.entity.ChatSession;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;

@Mapper
public interface ChatSessionMapper {
    ChatSession findById(Long id);
    int insert(ChatSession session);
    int endSession(@Param("id") Long id, @Param("reason") String reason, @Param("endTime") LocalDateTime endTime);
}
