package com.srms.room.entity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.hibernate.annotations.BatchSize;

import com.srms.common.entity.BaseEntity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "rooms")
public class Room extends BaseEntity {

    @Column(name = "room_number", nullable = false, unique = true, length = 20)
    private String roomNumber;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private RoomCategory category;

    @Column(name = "description", length = 2000)
    private String description;

    @Column(name = "price_per_night", nullable = false, precision = 10, scale = 2)
    private BigDecimal pricePerNight;

    @Column(name = "max_guests", nullable = false)
    private int maxGuests;

    /** Stored as text; use {@link #getStatus()} and {@link #setStatus(RoomStatus)}. */
    @Column(name = "status", nullable = false, length = 20)
    private String status = RoomStatus.ACTIVE.name();

    @ManyToMany
    @JoinTable(name = "room_facilities",
            joinColumns = @JoinColumn(name = "room_id"),
            inverseJoinColumns = @JoinColumn(name = "facility_id"))
    @BatchSize(size = 50)
    private Set<Facility> facilities = new LinkedHashSet<>();

    @OneToMany(mappedBy = "room", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC, id ASC")
    @BatchSize(size = 50)
    private List<RoomImage> images = new ArrayList<>();

    protected Room() {
        // required by JPA
    }

    public Room(String roomNumber, RoomCategory category, BigDecimal pricePerNight, int maxGuests) {
        this.roomNumber = roomNumber;
        this.category = category;
        this.pricePerNight = pricePerNight;
        this.maxGuests = maxGuests;
    }

    public Optional<RoomImage> getPrimaryImage() {
        return images.stream().filter(RoomImage::isPrimaryImage).findFirst()
                .or(() -> images.stream().findFirst());
    }

    public RoomImage addImage(String fileName) {
        boolean first = images.isEmpty();
        int nextOrder = images.stream().mapToInt(RoomImage::getSortOrder).max().orElse(0) + 1;
        RoomImage image = new RoomImage(this, fileName, first, nextOrder);
        images.add(image);
        return image;
    }

    // ----- getters and setters -----

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public RoomCategory getCategory() {
        return category;
    }

    public void setCategory(RoomCategory category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPricePerNight() {
        return pricePerNight;
    }

    public void setPricePerNight(BigDecimal pricePerNight) {
        this.pricePerNight = pricePerNight;
    }

    public int getMaxGuests() {
        return maxGuests;
    }

    public void setMaxGuests(int maxGuests) {
        this.maxGuests = maxGuests;
    }

    public RoomStatus getStatus() {
        return RoomStatus.valueOf(status);
    }

    public void setStatus(RoomStatus status) {
        this.status = status.name();
    }

    public Set<Facility> getFacilities() {
        return facilities;
    }

    public List<RoomImage> getImages() {
        return images;
    }
}
