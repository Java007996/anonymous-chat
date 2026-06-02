package com.opencod.mapper;

import com.opencod.model.entity.AiChat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface AiChatMapper {
    int insert(AiChat aiChat);
    List<AiChat> findByUserId(@Param("userId") Long userId, @Param("offset") int offset, @Param("limit") int limit);
    int countByUserIdAndToday(@Param("userId") Long userId);
    int deleteByUserId(Long userId);
}
