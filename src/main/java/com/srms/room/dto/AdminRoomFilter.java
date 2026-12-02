package com.srms.room.dto;

import com.srms.room.entity.RoomStatus;

/** Filters for the admin room list, bound from the query string. */
public class AdminRoomFilter {

    private String q;
    private Long categoryId;
    private RoomStatus status;
    private String sort;

    public String getQ() {
        return q;
    }

    public void setQ(String q) {
        this.q = q;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public RoomStatus getStatus() {
        return status;
    }

    public void setStatus(RoomStatus status) {
        this.status = status;
    }

    public String getSort() {
        return sort;
    }

    public void setSort(String sort) {
        this.sort = sort;
    }
}
