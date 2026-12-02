package com.srms.notification.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.srms.notification.entity.Announcement;
import com.srms.notification.entity.AnnouncementAudience;

public interface AnnouncementRepository extends JpaRepository<Announcement, Long> {

    @Query("select a from Announcement a where a.active = true and (a.expiresOn is null or a.expiresOn >= :today) "
            + "and a.audience in :audiences order by a.createdAt desc, a.id desc")
    List<Announcement> findCurrent(@Param("today") LocalDate today,
                                   @Param("audiences") Collection<AnnouncementAudience> audiences);

    List<Announcement> findAllByOrderByCreatedAtDescIdDesc();
}
