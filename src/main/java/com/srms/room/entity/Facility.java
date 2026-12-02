package com.srms.room.entity;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "facilities")
public class Facility extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 60)
    private String name;

    /** Bootstrap Icons class, for example bi-wifi. */
    @Column(name = "icon", nullable = false, length = 40)
    private String icon;

    protected Facility() {
        // required by JPA
    }

    public Facility(String name, String icon) {
        this.name = name;
        this.icon = icon;
    }

    public String getName() {
        return name;
    }

    public String getIcon() {
        return icon;
    }
}
