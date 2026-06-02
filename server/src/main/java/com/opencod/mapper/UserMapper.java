package com.opencod.mapper;

import com.opencod.model.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface UserMapper {
    User findById(Long id);
    User findByUsername(String username);
    int insert(User user);
    int update(User user);
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);
    int countBanCheck(@Param("userId") Long userId, @Param("hours") int hours);
    void deleteTempUsers(@Param("hours") int hours);
}
