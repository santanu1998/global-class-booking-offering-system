package com.undoschool.global_class_offering_booking_system.repositories;

import com.undoschool.global_class_offering_booking_system.entities.Parent;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ParentRepository extends JpaRepository<Parent, Long> {

    boolean existsByEmail(String email);

    /**
     * Acquires an exclusive row-level lock (SELECT ... FOR UPDATE) on the parent row.
     * Used in the booking transaction to serialise concurrent booking requests
     * for the same parent, preventing race conditions in conflict detection.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Parent p WHERE p.id = :id")
    Optional<Parent> findByIdWithLock(@Param("id") Long id);
}
