package com.srms.task.entity;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "task_notes")
public class TaskNote extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(name = "author_user_id", nullable = false)
    private Long authorUserId;

    @Column(name = "note", nullable = false, length = 500)
    private String note;

    protected TaskNote() {
        // required by JPA
    }

    public TaskNote(Task task, Long authorUserId, String note) {
        this.task = task;
        this.authorUserId = authorUserId;
        this.note = note;
    }

    public Long getAuthorUserId() {
        return authorUserId;
    }

    public String getNote() {
        return note;
    }
}
