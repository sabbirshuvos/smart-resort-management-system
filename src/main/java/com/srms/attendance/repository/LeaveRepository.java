package com.srms.attendance.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.attendance.entity.LeaveRequest;
import com.srms.attendance.entity.LeaveStatus;

public interface LeaveRepository extends JpaRepository<LeaveRequest, Long>, JpaSpecificationExecutor<LeaveRequest> {

    List<LeaveRequest> findByEmployee_IdOrderByStartDateDescIdDesc(Long employeeId);

    /** Pending or approved leave of the employee that overlaps the period. */
    @Query("select count(l) > 0 from LeaveRequest l where l.employee.id = :employeeId and l.status in :statuses "
            + "and l.startDate <= :to and l.endDate >= :from")
    boolean existsOverlap(@Param("employeeId") Long employeeId, @Param("statuses") Collection<LeaveStatus> statuses,
                          @Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("select count(l) > 0 from LeaveRequest l where l.employee.id = :employeeId "
            + "and l.status = com.srms.attendance.entity.LeaveStatus.APPROVED and l.startDate <= :date and l.endDate >= :date")
    boolean isOnApprovedLeave(@Param("employeeId") Long employeeId, @Param("date") LocalDate date);

    @Query("select l from LeaveRequest l where l.status = com.srms.attendance.entity.LeaveStatus.APPROVED "
            + "and l.startDate <= :to and l.endDate >= :from "
            + "and (:departmentId is null or l.employee.department.id = :departmentId) order by l.startDate")
    List<LeaveRequest> findApprovedInRange(@Param("from") LocalDate from, @Param("to") LocalDate to,
                                           @Param("departmentId") Long departmentId);

    long countByStatus(LeaveStatus status);

    Optional<LeaveRequest> findByIdAndEmployee_User_Id(Long id, Long userId);

    Page<LeaveRequest> findByEmployee_Department_IdOrderByCreatedAtDesc(Long departmentId, Pageable pageable);
}
