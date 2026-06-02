package com.opencod.model.entity;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class VipPackage {
    private Long id;
    private String name;
    private Integer durationDays;
    private BigDecimal price;
    private String description;
}
