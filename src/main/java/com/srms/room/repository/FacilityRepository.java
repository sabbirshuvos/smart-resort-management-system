package com.srms.room.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.srms.room.entity.Facility;

public interface FacilityRepository extends JpaRepository<Facility, Long> {

    List<Facility> findAllByOrderByNameAsc();
}
