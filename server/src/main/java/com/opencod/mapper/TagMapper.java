package com.opencod.mapper;

import com.opencod.model.entity.Tag;
import org.apache.ibatis.annotations.Mapper;
import java.util.List;

/**
 * 兴趣标签Mapper
 */
@Mapper
public interface TagMapper {
    List<Tag> findAll();
}
