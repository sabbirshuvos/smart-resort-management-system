package com.srms.billing.repository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.billing.entity.Payment;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query("select p from Payment p join fetch p.invoice where p.paidAt >= :from and p.paidAt < :to order by p.paidAt")
    List<Payment> findInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
