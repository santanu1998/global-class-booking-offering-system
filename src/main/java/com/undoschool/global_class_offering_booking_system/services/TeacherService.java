package com.undoschool.global_class_offering_booking_system.services;

import com.undoschool.global_class_offering_booking_system.dto.request.AddSessionRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateCourseRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateOfferingRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateTeacherRequest;
import com.undoschool.global_class_offering_booking_system.dto.response.CourseResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.OfferingResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.SessionResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.TeacherResponse;
import com.undoschool.global_class_offering_booking_system.entities.Course;
import com.undoschool.global_class_offering_booking_system.entities.Offering;
import com.undoschool.global_class_offering_booking_system.entities.Session;
import com.undoschool.global_class_offering_booking_system.entities.Teacher;
import com.undoschool.global_class_offering_booking_system.enums.OfferingStatus;
import com.undoschool.global_class_offering_booking_system.exception.BusinessException;
import com.undoschool.global_class_offering_booking_system.exception.ConflictException;
import com.undoschool.global_class_offering_booking_system.exception.ResourceNotFoundException;
import com.undoschool.global_class_offering_booking_system.repositories.CourseRepository;
import com.undoschool.global_class_offering_booking_system.repositories.OfferingRepository;
import com.undoschool.global_class_offering_booking_system.repositories.SessionRepository;
import com.undoschool.global_class_offering_booking_system.repositories.TeacherRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final CourseRepository courseRepository;
    private final OfferingRepository offeringRepository;
    private final SessionRepository sessionRepository;

    // ------------------------------------------------------------------ //
    //  Teacher                                                             //
    // ------------------------------------------------------------------ //

    @Transactional
    public TeacherResponse createTeacher(CreateTeacherRequest request) {
        if (teacherRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException(
                    "A teacher with email '" + request.getEmail() + "' already exists.");
        }
        validateTimezone(request.getTimezone());

        Teacher teacher = Teacher.builder()
                .name(request.getName())
                .email(request.getEmail())
                .timezone(request.getTimezone())
                .build();

        teacher = teacherRepository.save(teacher);
        log.info("Created teacher id={} name={}", teacher.getId(), teacher.getName());
        return toTeacherResponse(teacher);
    }

    // ------------------------------------------------------------------ //
    //  Course                                                              //
    // ------------------------------------------------------------------ //

    @Transactional
    public CourseResponse createCourse(Long teacherId, CreateCourseRequest request) {
        Teacher teacher = findTeacher(teacherId);

        Course course = Course.builder()
                .name(request.getName())
                .description(request.getDescription())
                .teacher(teacher)
                .build();

        course = courseRepository.save(course);
        log.info("Created course id={} name='{}' for teacher id={}", course.getId(), course.getName(), teacherId);
        return toCourseResponse(course);
    }

    // ------------------------------------------------------------------ //
    //  Offering                                                            //
    // ------------------------------------------------------------------ //

    @Transactional
    public OfferingResponse createOffering(Long teacherId, CreateOfferingRequest request) {
        Teacher teacher = findTeacher(teacherId);
        Course  course  = findCourse(request.getCourseId());

        if (!course.getTeacher().getId().equals(teacherId)) {
            throw new BusinessException("Course id=" + request.getCourseId()
                    + " does not belong to teacher id=" + teacherId);
        }

        Offering offering = Offering.builder()
                .course(course)
                .teacher(teacher)
                .name(request.getName())
                .description(request.getDescription())
                .maxCapacity(request.getMaxCapacity())
                .currentEnrollment(0)
                .status(OfferingStatus.ACTIVE)
                .build();

        offering = offeringRepository.save(offering);
        log.info("Created offering id={} name='{}' for teacher id={}", offering.getId(), offering.getName(), teacherId);
        return toOfferingResponse(offering, teacher.getTimezone());
    }

    // ------------------------------------------------------------------ //
    //  Session                                                             //
    // ------------------------------------------------------------------ //

    /**
     * Adds a session to an offering.
     * The teacher supplies datetimes in their own local timezone;
     * the service converts to UTC before persisting.
     */
    @Transactional
    public SessionResponse addSession(Long teacherId, Long offeringId, AddSessionRequest request) {
        Teacher  teacher  = findTeacher(teacherId);
        Offering offering = findOffering(offeringId);

        if (!offering.getTeacher().getId().equals(teacherId)) {
            throw new BusinessException("Offering id=" + offeringId
                    + " does not belong to teacher id=" + teacherId);
        }
        if (offering.getStatus() == OfferingStatus.CANCELLED) {
            throw new BusinessException("Cannot add sessions to a cancelled offering.");
        }

        ZoneId teacherZone = resolveZone(teacher.getTimezone());

        Instant startUtc = parseAndConvertToUtc(request.getStartDateTime(), teacherZone, "startDateTime");
        Instant endUtc   = parseAndConvertToUtc(request.getEndDateTime(),   teacherZone, "endDateTime");

        if (!endUtc.isAfter(startUtc)) {
            throw new BusinessException("End time must be after start time.");
        }

        Session session = Session.builder()
                .offering(offering)
                .teacher(teacher)
                .startTime(startUtc)
                .endTime(endUtc)
                .build();

        session = sessionRepository.save(session);
        log.info("Added session id={} to offering id={}", session.getId(), offeringId);
        return toSessionResponse(session, teacher.getTimezone());
    }

    // ------------------------------------------------------------------ //
    //  Queries                                                             //
    // ------------------------------------------------------------------ //

    @Transactional(readOnly = true)
    public TeacherResponse getTeacher(Long teacherId) {
        return toTeacherResponse(findTeacher(teacherId));
    }

    @Transactional(readOnly = true)
    public List<OfferingResponse> getTeacherOfferings(Long teacherId) {
        Teacher teacher = findTeacher(teacherId);
        List<Offering> offerings = offeringRepository.findByTeacherIdWithSessions(teacherId);
        return offerings.stream()
                .map(o -> toOfferingResponse(o, teacher.getTimezone()))
                .collect(Collectors.toList());
    }

    // ------------------------------------------------------------------ //
    //  Mapping helpers                                                     //
    // ------------------------------------------------------------------ //

    public TeacherResponse toTeacherResponse(Teacher t) {
        return TeacherResponse.builder()
                .id(t.getId())
                .name(t.getName())
                .email(t.getEmail())
                .timezone(t.getTimezone())
                .createdAt(t.getCreatedAt() != null ? t.getCreatedAt().toString() : null)
                .build();
    }

    public CourseResponse toCourseResponse(Course c) {
        return CourseResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .description(c.getDescription())
                .teacherId(c.getTeacher().getId())
                .teacherName(c.getTeacher().getName())
                .createdAt(c.getCreatedAt() != null ? c.getCreatedAt().toString() : null)
                .build();
    }

    public OfferingResponse toOfferingResponse(Offering o, String timezone) {
        List<Session> sessions = o.getSessions() != null ? o.getSessions() : Collections.emptyList();

        List<SessionResponse> sessionResponses = sessions.stream()
                .map(s -> toSessionResponse(s, timezone))
                .sorted((a, b) -> a.getStartTimeUtc().compareTo(b.getStartTimeUtc()))
                .collect(Collectors.toList());

        return OfferingResponse.builder()
                .id(o.getId())
                .courseId(o.getCourse().getId())
                .courseName(o.getCourse().getName())
                .teacherId(o.getTeacher().getId())
                .teacherName(o.getTeacher().getName())
                .name(o.getName())
                .description(o.getDescription())
                .maxCapacity(o.getMaxCapacity())
                .currentEnrollment(o.getCurrentEnrollment())
                .status(o.getStatus().name())
                .sessions(sessionResponses)
                .createdAt(o.getCreatedAt() != null ? o.getCreatedAt().toString() : null)
                .build();
    }

    public SessionResponse toSessionResponse(Session s, String timezone) {
        ZoneId   zoneId    = resolveZone(timezone);
        DateTimeFormatter fmt = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

        ZonedDateTime startLocal = s.getStartTime().atZone(zoneId);
        ZonedDateTime endLocal   = s.getEndTime().atZone(zoneId);

        return SessionResponse.builder()
                .id(s.getId())
                .offeringId(s.getOffering().getId())
                .teacherId(s.getTeacher().getId())
                .startTimeUtc(s.getStartTime().toString())
                .endTimeUtc(s.getEndTime().toString())
                .startTimeLocal(fmt.format(startLocal))
                .endTimeLocal(fmt.format(endLocal))
                .displayTimezone(timezone)
                .build();
    }

    // ------------------------------------------------------------------ //
    //  Private utilities                                                   //
    // ------------------------------------------------------------------ //

    private Teacher findTeacher(Long id) {
        return teacherRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher not found with id: " + id));
    }

    private Course findCourse(Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id: " + id));
    }

    private Offering findOffering(Long id) {
        return offeringRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offering not found with id: " + id));
    }

    private ZoneId resolveZone(String timezone) {
        try {
            return ZoneId.of(timezone);
        } catch (DateTimeException e) {
            throw new BusinessException("Invalid timezone: '" + timezone
                    + "'. Please use a valid IANA timezone (e.g. America/New_York, Asia/Kolkata).");
        }
    }

    private void validateTimezone(String timezone) {
        resolveZone(timezone); // throws BusinessException if invalid
    }

    private Instant parseAndConvertToUtc(String dateTimeStr, ZoneId zone, String fieldName) {
        try {
            LocalDateTime ldt = LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
            return ldt.atZone(zone).toInstant();
        } catch (DateTimeParseException e) {
            throw new BusinessException("Invalid datetime for '" + fieldName
                    + "': " + dateTimeStr + ". Expected format: yyyy-MM-ddTHH:mm:ss");
        }
    }
}
