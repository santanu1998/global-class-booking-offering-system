package com.undoschool.global_class_offering_booking_system.controllers;

import com.undoschool.global_class_offering_booking_system.dto.request.AddSessionRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateCourseRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateOfferingRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateTeacherRequest;
import com.undoschool.global_class_offering_booking_system.dto.response.*;
import com.undoschool.global_class_offering_booking_system.services.TeacherService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
@Tag(name = "Teacher APIs", description = "Endpoints for teachers to manage courses, offerings, and sessions")
public class TeacherController {

    private final TeacherService teacherService;

    // ──────────────────────── Teacher ──────────────────────────────────── //

    @PostMapping
    @Operation(summary = "Create a new teacher account")
    public ResponseEntity<ApiResponse<TeacherResponse>> createTeacher(
            @Valid @RequestBody CreateTeacherRequest request) {
        TeacherResponse response = teacherService.createTeacher(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Teacher created successfully.", response));
    }

    @GetMapping("/{teacherId}")
    @Operation(summary = "Get teacher profile")
    public ResponseEntity<ApiResponse<TeacherResponse>> getTeacher(
            @PathVariable Long teacherId) {
        return ResponseEntity.ok(ApiResponse.success(teacherService.getTeacher(teacherId)));
    }

    // ──────────────────────── Course ───────────────────────────────────── //

    @PostMapping("/{teacherId}/courses")
    @Operation(summary = "Create a course under a teacher")
    public ResponseEntity<ApiResponse<CourseResponse>> createCourse(
            @PathVariable Long teacherId,
            @Valid @RequestBody CreateCourseRequest request) {
        CourseResponse response = teacherService.createCourse(teacherId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Course created successfully.", response));
    }

    // ──────────────────────── Offering ─────────────────────────────────── //

    @PostMapping("/{teacherId}/offerings")
    @Operation(summary = "Create an offering (section) for a course")
    public ResponseEntity<ApiResponse<OfferingResponse>> createOffering(
            @PathVariable Long teacherId,
            @Valid @RequestBody CreateOfferingRequest request) {
        OfferingResponse response = teacherService.createOffering(teacherId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Offering created successfully.", response));
    }

    @GetMapping("/{teacherId}/offerings")
    @Operation(summary = "Get all offerings created by a teacher (with sessions in teacher's timezone)")
    public ResponseEntity<ApiResponse<List<OfferingResponse>>> getTeacherOfferings(
            @PathVariable Long teacherId) {
        List<OfferingResponse> offerings = teacherService.getTeacherOfferings(teacherId);
        return ResponseEntity.ok(ApiResponse.success(offerings));
    }

    // ──────────────────────── Session ──────────────────────────────────── //

    @PostMapping("/{teacherId}/offerings/{offeringId}/sessions")
    @Operation(summary = "Add a session to an offering",
            description = "Provide startDateTime and endDateTime in the teacher's local timezone " +
                    "(format: yyyy-MM-ddTHH:mm:ss). The service converts to UTC automatically.")
    public ResponseEntity<ApiResponse<SessionResponse>> addSession(
            @PathVariable Long teacherId,
            @PathVariable Long offeringId,
            @Valid @RequestBody AddSessionRequest request) {
        SessionResponse response = teacherService.addSession(teacherId, offeringId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Session added successfully.", response));
    }
}
