package com.srms.notification.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.notification.entity.AuditLog;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    /** Empty strings mean "no filter". */
    @Query("select a from AuditLog a where (:action = '' or a.action = :action) "
            + "and lower(coalesce(a.actorEmail, '')) like :actor "
            + "and a.createdAt >= :from and a.createdAt < :to order by a.createdAt desc, a.id desc")
    Page<AuditLog> search(@Param("action") String action, @Param("actor") String actorPattern,
                          @Param("from") LocalDateTime from, @Param("to") LocalDateTime to, Pageable pageable);

    @Query("select distinct a.action from AuditLog a order by a.action")
    List<String> findActions();

    List<AuditLog> findTop10ByOrderByCreatedAtDescIdDesc();
}
