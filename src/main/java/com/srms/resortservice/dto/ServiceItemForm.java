package com.srms.resortservice.dto;

import java.math.BigDecimal;

import com.srms.resortservice.entity.ServiceCategory;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class ServiceItemForm {

    @NotBlank(message = "Enter a name.")
    @Size(max = 100, message = "The name can be up to 100 characters.")
    private String name;

    @NotNull(message = "Choose a category.")
    private ServiceCategory category;

    @Size(max = 500, message = "The description can be up to 500 characters.")
    private String description;

    @NotNull(message = "Enter a price (0 for free).")
    @DecimalMin(value = "0.00", message = "The price can't be negative.")
    @DecimalMax(value = "999999.99", message = "That price is too high.")
    private BigDecimal price;

    @NotNull(message = "Choose the department that fulfils it.")
    private Long departmentId;

    private boolean active = true;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ServiceCategory getCategory() {
        return category;
    }

    public void setCategory(ServiceCategory category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Long getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Long departmentId) {
        this.departmentId = departmentId;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
