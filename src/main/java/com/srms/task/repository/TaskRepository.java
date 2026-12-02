package com.srms.task.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.task.entity.Task;
import com.srms.task.entity.TaskStatus;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    List<Task> findByAssignedTo_User_IdAndStatusInOrderByDueDateAscIdAsc(Long userId, java.util.Collection<TaskStatus> statuses);

    @Query("select t.status, count(t) from Task t where (:departmentId is null or t.department.id = :departmentId) group by t.status")
    List<Object[]> countByStatus(@Param("departmentId") Long departmentId);

    @Query("select count(t) from Task t where t.status in :open and t.dueDate < :today "
            + "and (:departmentId is null or t.department.id = :departmentId)")
    long countOverdue(@Param("open") java.util.Collection<TaskStatus> open, @Param("today") LocalDate today,
                      @Param("departmentId") Long departmentId);

    @Query("select t.department.name, count(t) from Task t where t.department is not null group by t.department.name order by t.department.name")
    List<Object[]> countByDepartment();
}
