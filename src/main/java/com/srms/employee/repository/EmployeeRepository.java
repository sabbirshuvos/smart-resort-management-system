package com.srms.employee.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.employee.entity.Employee;

public interface EmployeeRepository extends JpaRepository<Employee, Long>, JpaSpecificationExecutor<Employee> {

    Optional<Employee> findByUser_Id(Long userId);

    List<Employee> findByDepartment_IdOrderByUser_FullNameAsc(Long departmentId);

    long countByDepartment_Id(Long departmentId);

    @Query("select e from Employee e where e.user.enabled = true order by e.user.fullName")
    List<Employee> findAllActive();

    @Query("select e from Employee e where e.user.enabled = true and e.department.id = :departmentId order by e.user.fullName")
    List<Employee> findActiveInDepartment(@Param("departmentId") Long departmentId);

    @Query("select count(e) from Employee e where e.user.enabled = true")
    long countActive();
}
