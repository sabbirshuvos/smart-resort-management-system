package com.srms.feedback.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.srms.feedback.entity.Review;
import com.srms.feedback.entity.ReviewStatus;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBooking_Id(Long bookingId);

    Optional<Review> findByBooking_IdAndGuest_User_Id(Long bookingId, Long userId);

    List<Review> findByGuest_User_IdOrderByCreatedAtDesc(Long userId);

    Page<Review> findByStatusOrderByCreatedAtDesc(ReviewStatus status, Pageable pageable);

    Page<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<Review> findTop3ByStatusOrderByRatingDescCreatedAtDesc(ReviewStatus status);

    @Query("select avg(r.rating) from Review r where r.status = com.srms.feedback.entity.ReviewStatus.PUBLISHED")
    Double averagePublishedRating();

    @Query("select count(r) from Review r where r.status = com.srms.feedback.entity.ReviewStatus.PUBLISHED")
    long countPublished();

    @Query("select r.rating, count(r) from Review r where r.status = com.srms.feedback.entity.ReviewStatus.PUBLISHED group by r.rating")
    List<Object[]> ratingDistribution();
}
