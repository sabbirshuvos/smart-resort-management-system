package com.srms.resortservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.srms.resortservice.entity.ServiceItem;

public interface ServiceItemRepository extends JpaRepository<ServiceItem, Long> {

    List<ServiceItem> findByActiveTrueOrderByCategoryAscNameAsc();

    List<ServiceItem> findAllByOrderByCategoryAscNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
