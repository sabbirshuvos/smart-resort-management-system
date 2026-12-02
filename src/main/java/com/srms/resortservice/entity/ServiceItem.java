package com.srms.resortservice.entity;

import java.math.BigDecimal;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.srms.common.entity.BaseEntity;
import com.srms.employee.entity.Department;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "service_items")
public class ServiceItem extends BaseEntity {

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "category", nullable = false, length = 20)
    private ServiceCategory category;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Column(name = "active", nullable = false)
    private boolean active = true;

    protected ServiceItem() {
        // required by JPA
    }

    public ServiceItem(String name, ServiceCategory category, String description, BigDecimal price, Department department) {
        update(name, category, description, price, department);
    }

    public final void update(String name, ServiceCategory category, String description, BigDecimal price, Department department) {
        this.name = name;
        this.category = category;
        this.description = description;
        this.price = price;
        this.department = department;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public ServiceCategory getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Department getDepartment() {
        return department;
    }

    public boolean isActive() {
        return active;
    }
}
