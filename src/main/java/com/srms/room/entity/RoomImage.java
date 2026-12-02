package com.srms.room.entity;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "room_images")
public class RoomImage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    /** Name of the stored file inside the rooms upload folder. */
    @Column(name = "file_name", nullable = false, length = 100)
    private String fileName;

    @Column(name = "is_primary", nullable = false)
    private boolean primaryImage;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected RoomImage() {
        // required by JPA
    }

    public RoomImage(Room room, String fileName, boolean primaryImage, int sortOrder) {
        this.room = room;
        this.fileName = fileName;
        this.primaryImage = primaryImage;
        this.sortOrder = sortOrder;
    }

    public Room getRoom() {
        return room;
    }

    public String getFileName() {
        return fileName;
    }

    public boolean isPrimaryImage() {
        return primaryImage;
    }

    public void setPrimaryImage(boolean primaryImage) {
        this.primaryImage = primaryImage;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}
