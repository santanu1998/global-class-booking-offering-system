package com.undoschool.global_class_offering_booking_system.services;

import com.undoschool.global_class_offering_booking_system.dto.request.BookOfferingRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateParentRequest;
import com.undoschool.global_class_offering_booking_system.dto.response.BookingResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.OfferingResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.ParentResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.SessionResponse;
import com.undoschool.global_class_offering_booking_system.entities.Booking;
import com.undoschool.global_class_offering_booking_system.entities.Offering;
import com.undoschool.global_class_offering_booking_system.entities.Parent;
import com.undoschool.global_class_offering_booking_system.entities.Session;
import com.undoschool.global_class_offering_booking_system.enums.BookingStatus;
import com.undoschool.global_class_offering_booking_system.enums.OfferingStatus;
import com.undoschool.global_class_offering_booking_system.exception.BusinessException;
import com.undoschool.global_class_offering_booking_system.exception.ConflictException;
import com.undoschool.global_class_offering_booking_system.exception.ResourceNotFoundException;
import com.undoschool.global_class_offering_booking_system.repositories.BookingRepository;
import com.undoschool.global_class_offering_booking_system.repositories.OfferingRepository;
import com.undoschool.global_class_offering_booking_system.repositories.ParentRepository;
import com.undoschool.global_class_offering_booking_system.repositories.SessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParentService {

    private final ParentRepository parentRepository;
    private final OfferingRepository offeringRepository;
    private final SessionRepository sessionRepository;
    private final BookingRepository bookingRepository;
    private final TeacherService teacherService;   // reuse mapping helpers

    // ------------------------------------------------------------------ //
    //  Parent                                                              //
    // ------------------------------------------------------------------ //

    @Transactional
    public ParentResponse createParent(CreateParentRequest request) {
        if (parentRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException(
                    "A parent with email '" + request.getEmail() + "' already exists.");
        }
        validateTimezone(request.getTimezone());

        Parent parent = Parent.builder()
                .name(request.getName())
                .email(request.getEmail())
                .timezone(request.getTimezone())
                .build();

        parent = parentRepository.save(parent);
        log.info("Created parent id={} name={}", parent.getId(), parent.getName());
        return toParentResponse(parent);
    }

    // ------------------------------------------------------------------ //
    //  Browse offerings                                                    //
    // ------------------------------------------------------------------ //

    /**
     * Returns all ACTIVE offerings. Session times are displayed in the
     * requested timezone (defaults to UTC when not provided).
     */
    @Transactional(readOnly = true)
    public List<OfferingResponse> getAvailableOfferings(String timezone) {
        String tz = (timezone != null && !timezone.isBlank()) ? timezone : "UTC";
        validateTimezone(tz);

        List<Offering> offerings = offeringRepository.findByStatusWithSessions(OfferingStatus.ACTIVE);
        return offerings.stream()
                .map(o -> teacherService.toOfferingResponse(o, tz))
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Booking                                                             //
    // ------------------------------------------------------------------ //

    /**
     * Books an offering for a parent.
     *
     * Concurrency safety strategy
     * ─────────────────────────────────────────────────────────────────────
     * 1. Pessimistic write lock on the parent row (SELECT ... FOR UPDATE).
     *    Serialises all concurrent booking requests from the same parent so
     *    that conflict detection never sees a stale snapshot.
     *
     * 2. Atomic enrollment increment via a conditional UPDATE query.
     *    Only increments if current_enrollment < max_capacity, ensuring two
     *    concurrent requests cannot both claim the last seat.
     *
     * 3. @Version on Booking acts as an additional safety net against
     *    unintended concurrent updates to an existing booking row.
     */
    @Transactional
    public BookingResponse bookOffering(Long parentId, BookOfferingRequest request) {

        // ── 1. Lock the parent row to serialise concurrent bookings ──────
        Parent parent = parentRepository.findByIdWithLock(parentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent not found with id: " + parentId));

        // ── 2. Validate the offering ──────────────────────────────────────
        Offering offering = offeringRepository.findById(request.getOfferingId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Offering not found with id: " + request.getOfferingId()));

        if (offering.getStatus() != OfferingStatus.ACTIVE) {
            throw new BusinessException("Offering '" + offering.getName() + "' is not available for booking.");
        }

        // ── 3. Ensure the offering has at least one session ───────────────
        List<Session> sessions = sessionRepository.findByOfferingIdOrderByStartTime(offering.getId());
        if (sessions.isEmpty()) {
            throw new BusinessException("Offering '" + offering.getName()
                    + "' has no sessions scheduled yet.");
        }

        // ── 4. Prevent duplicate booking ──────────────────────────────────
        if (bookingRepository.existsByParentIdAndOfferingIdAndStatus(
                parentId, offering.getId(), BookingStatus.CONFIRMED)) {
            throw new ConflictException("You have already booked offering '"
                    + offering.getName() + "'.");
        }

        // ── 5. Time-conflict detection ────────────────────────────────────
        long conflicts = bookingRepository.countConflictingSessions(parentId, offering.getId());
        if (conflicts > 0) {
            throw new ConflictException(
                    "One or more sessions in offering '" + offering.getName()
                            + "' overlap with your existing confirmed bookings. "
                            + "Please review your schedule before booking.");
        }

        // ── 6. Capacity check (atomic increment) ─────────────────────────
        if (offering.getMaxCapacity() != null) {
            int updated = offeringRepository.incrementEnrollmentIfCapacityAvailable(offering.getId());
            if (updated == 0) {
                throw new ConflictException("Offering '" + offering.getName()
                        + "' is fully booked (capacity: " + offering.getMaxCapacity() + ").");
            }
        }

        // ── 7. Persist the booking ────────────────────────────────────────
        Booking booking = Booking.builder()
                .parent(parent)
                .offering(offering)
                .status(BookingStatus.CONFIRMED)
                .build();

        booking = bookingRepository.save(booking);
        log.info("Parent id={} booked offering id={} (booking id={})",
                parentId, offering.getId(), booking.getId());

        return toBookingResponse(booking, sessions, parent.getTimezone());
    }

    // ------------------------------------------------------------------ //
    //  Parent's bookings                                                   //
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public ParentResponse getParent(Long parentId) {
        return toParentResponse(findParent(parentId));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookings(Long parentId) {
        Parent parent = findParent(parentId);
        List<Booking> bookings = bookingRepository.findByParentIdWithDetails(parentId);
        return bookings.stream()
                .map(b -> {
                    List<Session> sessions = sessionRepository
                            .findByOfferingIdOrderByStartTime(b.getOffering().getId());
                    return toBookingResponse(b, sessions, parent.getTimezone());
                })
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Mapping helpers                                                     //
    // ------------------------------------------------------------------ //

    private ParentResponse toParentResponse(Parent p) {
        return ParentResponse.builder()
                .id(p.getId())
                .name(p.getName())
                .email(p.getEmail())
                .timezone(p.getTimezone())
                .createdAt(p.getCreatedAt() != null ? p.getCreatedAt().toString() : null)
                .build();
    }

    private BookingResponse toBookingResponse(Booking b, List<Session> sessions, String timezone) {
        Offering o = b.getOffering();

        List<SessionResponse> sessionResponses = sessions.stream()
                .map(s -> teacherService.toSessionResponse(s, timezone))
                .collect(Collectors.toList());

        return BookingResponse.builder()
                .id(b.getId())
                .parentId(b.getParent().getId())
                .parentName(b.getParent().getName())
                .offeringId(o.getId())
                .offeringName(o.getName())
                .courseName(o.getCourse().getName())
                .teacherId(o.getTeacher().getId())
                .teacherName(o.getTeacher().getName())
                .status(b.getStatus().name())
                .sessions(sessionResponses)
                .bookedAt(b.getBookedAt() != null ? b.getBookedAt().toString() : null)
                .build();
    }

    // ------------------------------------------------------------------ //
    //  Private utilities                                                   //
    // ------------------------------------------------------------------ //

    private Parent findParent(Long id) {
        return parentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parent not found with id: " + id));
    }

    private void validateTimezone(String timezone) {
        try {
            ZoneId.of(timezone);
        } catch (DateTimeException e) {
            throw new BusinessException("Invalid timezone: '" + timezone
                    + "'. Use a valid IANA timezone (e.g. America/New_York, Asia/Kolkata).");
        }
    }
}
