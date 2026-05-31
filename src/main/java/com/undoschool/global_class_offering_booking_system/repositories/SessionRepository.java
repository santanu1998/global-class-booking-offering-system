package com.undoschool.global_class_offering_booking_system.repositories;

import com.undoschool.global_class_offering_booking_system.entities.Session;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SessionRepository extends JpaRepository<Session, Long> {

    @Query("SELECT s FROM Session s WHERE s.offering.id = :offeringId ORDER BY s.startTime ASC")
    List<Session> findByOfferingIdOrderByStartTime(@Param("offeringId") Long offeringId);
}
