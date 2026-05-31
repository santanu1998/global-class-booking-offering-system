package com.undoschool.global_class_offering_booking_system.entities;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@Table(name = "sessions")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Session {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offering_id", nullable = false)
    private Offering offering;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    /**
     * Start time stored in UTC.
     * Teachers input in their local timezone; the service converts to UTC before persisting.
     */
    @Column(name = "start_time", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant startTime;

    /**
     * End time stored in UTC.
     */
    @Column(name = "end_time", nullable = false, columnDefinition = "DATETIME(6)")
    private Instant endTime;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}
