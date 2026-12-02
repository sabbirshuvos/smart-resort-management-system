package com.srms.user.entity;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * A row in the roles table. The name is stored as plain text and converted with
 * {@link #getRoleName()}, which keeps schema validation simple on MySQL.
 */
@Entity
@Table(name = "roles")
public class Role extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 30)
    private String name;

    protected Role() {
        // required by JPA
    }

    public Role(RoleName roleName) {
        this.name = roleName.name();
    }

    public String getName() {
        return name;
    }

    public RoleName getRoleName() {
        return RoleName.valueOf(name);
    }
}
