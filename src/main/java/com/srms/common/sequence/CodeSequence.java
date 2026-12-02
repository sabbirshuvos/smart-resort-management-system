package com.srms.common.sequence;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** A named counter used to build human-friendly codes such as BK-2026-00001. */
@Entity
@Table(name = "code_sequences")
public class CodeSequence extends BaseEntity {

    @Column(name = "name", nullable = false, unique = true, length = 30)
    private String name;

    @Column(name = "next_value", nullable = false)
    private long nextValue = 1;

    protected CodeSequence() {
        // required by JPA
    }

    public CodeSequence(String name) {
        this.name = name;
    }

    /** Returns the current value and advances the counter. */
    public long take() {
        return nextValue++;
    }

    public String getName() {
        return name;
    }
}
