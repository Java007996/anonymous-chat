package com.opencod.mapper;

import com.opencod.model.entity.UserVip;
import com.opencod.model.entity.VipPackage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface VipMapper {
    UserVip findByUserId(Long userId);
    int insert(UserVip userVip);
    int updateExpireAt(@Param("userId") Long userId, @Param("expireAt") LocalDateTime expireAt);
    List<VipPackage> findAllPackages();
}
