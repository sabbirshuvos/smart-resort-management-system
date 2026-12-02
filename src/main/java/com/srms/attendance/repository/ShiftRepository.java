package com.srms.attendance.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.attendance.entity.Shift;
import com.srms.attendance.entity.ShiftStatus;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    @Query("select s from Shift s where s.shiftDate between :from and :to and s.status = :status "
            + "and (:departmentId is null or s.employee.department.id = :departmentId) "
            + "order by s.shiftDate, s.startTime, s.employee.user.fullName")
    List<Shift> findInRange(@Param("from") LocalDate from, @Param("to") LocalDate to,
                            @Param("status") ShiftStatus status, @Param("departmentId") Long departmentId);

    List<Shift> findByEmployee_IdAndShiftDateBetweenAndStatusOrderByShiftDateAscStartTimeAsc(Long employeeId,
            LocalDate from, LocalDate to, ShiftStatus status);

    List<Shift> findByEmployee_IdAndShiftDateAndStatus(Long employeeId, LocalDate date, ShiftStatus status);

    Optional<Shift> findFirstByEmployee_IdAndShiftDateAndStatusOrderByStartTimeAsc(Long employeeId, LocalDate date, ShiftStatus status);

    /** Cancels the scheduled shifts of an employee inside an approved leave period. Returns how many were cancelled. */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Shift s set s.status = com.srms.attendance.entity.ShiftStatus.CANCELLED, s.notes = 'Cancelled: approved leave' "
            + "where s.employee.id = :employeeId and s.shiftDate between :from and :to "
            + "and s.status = com.srms.attendance.entity.ShiftStatus.SCHEDULED")
    int cancelInRange(@Param("employeeId") Long employeeId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    long countByShiftDateAndStatus(LocalDate date, ShiftStatus status);
}
