package com.opencod.model.entity;

import lombok.Data;

/**
 * 兴趣标签实体
 */
@Data
public class Tag {
    private Long id;
    private String name;
    private String icon;
    private Integer sortOrder;
}
