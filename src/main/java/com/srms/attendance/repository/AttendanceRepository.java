package com.srms.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.attendance.entity.AttendanceRecord;

public interface AttendanceRepository extends JpaRepository<AttendanceRecord, Long> {

    Optional<AttendanceRecord> findByEmployee_IdAndWorkDate(Long employeeId, LocalDate workDate);

    List<AttendanceRecord> findByEmployee_IdOrderByWorkDateDesc(Long employeeId, org.springframework.data.domain.Pageable pageable);

    @Query("select a from AttendanceRecord a where a.workDate between :from and :to "
            + "and (:departmentId is null or a.employee.department.id = :departmentId) "
            + "order by a.workDate desc, a.employee.user.fullName")
    List<AttendanceRecord> findInRange(@Param("from") LocalDate from, @Param("to") LocalDate to,
                                       @Param("departmentId") Long departmentId);

    long countByWorkDate(LocalDate date);
}
