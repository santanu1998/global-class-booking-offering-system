package com.undoschool.global_class_offering_booking_system.repositories;

import com.undoschool.global_class_offering_booking_system.entities.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long> {

    boolean existsByEmail(String email);
}
