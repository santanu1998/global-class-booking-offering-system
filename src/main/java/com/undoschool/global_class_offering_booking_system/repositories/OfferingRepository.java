package com.undoschool.global_class_offering_booking_system.repositories;

import com.undoschool.global_class_offering_booking_system.entities.Offering;
import com.undoschool.global_class_offering_booking_system.enums.OfferingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OfferingRepository extends JpaRepository<Offering, Long> {

    @Query("SELECT o FROM Offering o JOIN FETCH o.sessions WHERE o.teacher.id = :teacherId ORDER BY o.createdAt DESC")
    List<Offering> findByTeacherIdWithSessions(@Param("teacherId") Long teacherId);

    @Query("SELECT o FROM Offering o JOIN FETCH o.sessions WHERE o.status = :status ORDER BY o.createdAt DESC")
    List<Offering> findByStatusWithSessions(@Param("status") OfferingStatus status);

    /**
     * Atomically increments enrollment only if capacity allows.
     * Returns the number of rows updated (0 = fully booked, 1 = success).
     * This is safe under concurrent load because MySQL evaluates the WHERE
     * clause atomically — only one transaction will win when the last slot is taken.
     */
    @Modifying
    @Query("UPDATE Offering o SET o.currentEnrollment = o.currentEnrollment + 1 " +
            "WHERE o.id = :id AND (o.maxCapacity IS NULL OR o.currentEnrollment < o.maxCapacity)")
    int incrementEnrollmentIfCapacityAvailable(@Param("id") Long id);
}
