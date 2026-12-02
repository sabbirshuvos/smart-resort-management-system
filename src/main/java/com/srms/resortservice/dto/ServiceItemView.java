package com.srms.resortservice.dto;

import java.math.BigDecimal;

import com.srms.resortservice.entity.ServiceCategory;

public record ServiceItemView(Long id, String name, ServiceCategory category, String description, BigDecimal price,
                              Long departmentId, String departmentName, boolean active) {
}
