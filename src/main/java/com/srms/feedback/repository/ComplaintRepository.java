package com.srms.feedback.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.feedback.entity.Complaint;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {

    List<Complaint> findByGuest_User_IdOrderByCreatedAtDescIdDesc(Long userId);

    @Query("select c.status, count(c) from Complaint c where (:departmentId is null or c.department.id = :departmentId) group by c.status")
    List<Object[]> countByStatus(@Param("departmentId") Long departmentId);

    @Query("select c.category, count(c) from Complaint c group by c.category")
    List<Object[]> countByCategory();
}
