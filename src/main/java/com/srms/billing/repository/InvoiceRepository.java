package com.srms.billing.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.billing.entity.Invoice;
import com.srms.billing.entity.InvoiceStatus;

import jakarta.persistence.LockModeType;

public interface InvoiceRepository extends JpaRepository<Invoice, Long>, JpaSpecificationExecutor<Invoice> {

    Optional<Invoice> findByBooking_Id(Long bookingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.id = :id")
    Optional<Invoice> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from Invoice i where i.booking.id = :bookingId")
    Optional<Invoice> findByBookingIdForUpdate(@Param("bookingId") Long bookingId);

    Page<Invoice> findByGuest_User_IdOrderByIssuedAtDescIdDesc(Long userId, Pageable pageable);

    Optional<Invoice> findByIdAndGuest_User_Id(Long id, Long userId);

    List<Invoice> findByGuest_User_IdAndStatusIn(Long userId, Collection<InvoiceStatus> statuses);

    List<Invoice> findByStatusNot(InvoiceStatus status);
}
