package com.srms.resortservice.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.resortservice.entity.ServiceRequest;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long>, JpaSpecificationExecutor<ServiceRequest> {

    List<ServiceRequest> findByGuest_User_IdOrderByCreatedAtDescIdDesc(Long userId);

    @Query("select r.status, count(r) from ServiceRequest r where (:departmentId is null or r.department.id = :departmentId) group by r.status")
    List<Object[]> countByStatus(@Param("departmentId") Long departmentId);

    @Query("select r.serviceItem.name, count(r), coalesce(sum(r.quantity * r.unitPrice), 0) from ServiceRequest r "
            + "where r.status = com.srms.resortservice.entity.ServiceRequestStatus.COMPLETED group by r.serviceItem.name order by count(r) desc")
    List<Object[]> completedByItem();
}
