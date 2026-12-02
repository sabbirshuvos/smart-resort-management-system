
package com.srms.booking.repository;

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

import com.srms.booking.entity.Booking;
import com.srms.booking.entity.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long>, JpaSpecificationExecutor<Booking> {

    /** True when another booking in one of the given statuses overlaps the dates (check-out day is free). */
    @Query("select count(b) > 0 from Booking b where b.room.id = :roomId and b.status in :statuses "
            + "and b.checkIn < :checkOut and b.checkOut > :checkIn and b.id <> :excludeId")
    boolean existsOverlap(@Param("roomId") Long roomId, @Param("statuses") Collection<BookingStatus> statuses,
                          @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut,
                          @Param("excludeId") Long excludeId);

    @Query("select distinct b.room.id from Booking b where b.status in :statuses "
            + "and b.checkIn < :checkOut and b.checkOut > :checkIn")
    List<Long> findBookedRoomIds(@Param("statuses") Collection<BookingStatus> statuses,
                                 @Param("checkIn") LocalDate checkIn, @Param("checkOut") LocalDate checkOut);

    Page<Booking> findByGuest_User_IdOrderByCreatedAtDescIdDesc(Long userId, Pageable pageable);

    List<Booking> findTop5ByGuest_User_IdOrderByCreatedAtDescIdDesc(Long userId);

    Optional<Booking> findByIdAndGuest_User_Id(Long id, Long userId);

    @Query("select b.status, count(b) from Booking b group by b.status")
    List<Object[]> countByStatus();

    @Query("select b from Booking b where b.status in :statuses and b.checkIn <= :to and b.checkOut >= :from")
    List<Booking> findOverlappingRange(@Param("statuses") Collection<BookingStatus> statuses,
                                       @Param("from") LocalDate from, @Param("to") LocalDate to);

    List<Booking> findByGuest_User_IdAndStatusIn(Long userId, Collection<BookingStatus> statuses);

    @Query("select b from Booking b where b.status = :status and b.checkIn = :checkIn order by b.id asc")
    List<Booking> findByStatusAndCheckInOrderByIdAsc(
            @Param("status") BookingStatus status,
            @Param("checkIn") LocalDate checkIn);

    @Query("select b from Booking b where b.status = :status and b.checkOut = :checkOut order by b.id asc")
    List<Booking> findByStatusAndCheckOutOrderByIdAsc(
            @Param("status") BookingStatus status,
            @Param("checkOut") LocalDate checkOut);

    @Query("select count(b) > 0 from Booking b where b.guest.user.id = :userId "
            + "and b.room.id = :roomId and b.checkIn = :checkIn and b.checkOut = :checkOut "
            + "and b.status in :statuses")
    boolean existsByGuest_User_IdAndRoom_IdAndCheckInAndCheckOutAndStatusIn(
            @Param("userId") Long userId,
            @Param("roomId") Long roomId,
            @Param("checkIn") LocalDate checkIn,
            @Param("checkOut") LocalDate checkOut,
            @Param("statuses") Collection<BookingStatus> statuses);

    @Query("select b from Booking b where b.createdAt >= :from and b.createdAt < :to order by b.createdAt")
    List<Booking> findCreatedBetween(@Param("from") java.time.LocalDateTime from,
                                     @Param("to") java.time.LocalDateTime to);
}
