package com.opencod.mapper;

import com.opencod.model.entity.AiFriend;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AiFriendMapper {
    AiFriend findByUserId(Long userId);
    int insert(AiFriend aiFriend);
    int update(AiFriend aiFriend);
    int deleteByUserId(Long userId);
}
