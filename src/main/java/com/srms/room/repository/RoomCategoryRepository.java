package com.srms.room.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.srms.room.entity.RoomCategory;

public interface RoomCategoryRepository extends JpaRepository<RoomCategory, Long> {

    List<RoomCategory> findAllByOrderBySortOrderAscIdAsc();
}
