package com.undoschool.global_class_offering_booking_system.repositories;

import com.undoschool.global_class_offering_booking_system.entities.Booking;
import com.undoschool.global_class_offering_booking_system.enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("SELECT b FROM Booking b JOIN FETCH b.offering o JOIN FETCH o.sessions " +
            "WHERE b.parent.id = :parentId ORDER BY b.bookedAt DESC")
    List<Booking> findByParentIdWithDetails(@Param("parentId") Long parentId);

    boolean existsByParentIdAndOfferingIdAndStatus(Long parentId, Long offeringId, BookingStatus status);

    /**
     * Detects scheduling conflicts between a new offering and a parent's confirmed bookings.
     *
     * Algorithm (overlap condition):  A overlaps B  iff  A.start < B.end  AND  A.end > B.start
     *
     * The query self-joins the sessions table:
     *   ns = sessions belonging to the new offering
     *   es = sessions belonging to offerings already confirmed-booked by this parent
     *
     * Any row returned means at least one session in the new offering overlaps
     * with at least one session in an existing confirmed booking.
     */
    @Query(value = """
            SELECT COUNT(*)
            FROM   sessions ns
            INNER JOIN sessions es
                   ON  es.start_time < ns.end_time
                   AND es.end_time   > ns.start_time
            INNER JOIN bookings b
                   ON  b.offering_id = es.offering_id
            WHERE  ns.offering_id = :newOfferingId
            AND    b.parent_id    = :parentId
            AND    b.status       = 'CONFIRMED'
            """, nativeQuery = true)
    long countConflictingSessions(@Param("parentId") Long parentId,
                                  @Param("newOfferingId") Long newOfferingId);
}
