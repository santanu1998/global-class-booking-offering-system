package com.undoschool.global_class_offering_booking_system.controllers;

import com.undoschool.global_class_offering_booking_system.dto.request.BookOfferingRequest;
import com.undoschool.global_class_offering_booking_system.dto.request.CreateParentRequest;
import com.undoschool.global_class_offering_booking_system.dto.response.ApiResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.BookingResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.OfferingResponse;
import com.undoschool.global_class_offering_booking_system.dto.response.ParentResponse;
import com.undoschool.global_class_offering_booking_system.services.ParentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Parent APIs", description = "Endpoints for parents/students to browse and book offerings")
public class ParentController {

    private final ParentService parentService;

    // ──────────────────────── Parent ───────────────────────────────────── //

    @PostMapping("/api/parents")
    @Operation(summary = "Register a new parent/student account")
    public ResponseEntity<ApiResponse<ParentResponse>> createParent(
            @Valid @RequestBody CreateParentRequest request) {
        ParentResponse response = parentService.createParent(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Parent registered successfully.", response));
    }

    @GetMapping("/api/parents/{parentId}")
    @Operation(summary = "Get parent profile")
    public ResponseEntity<ApiResponse<ParentResponse>> getParent(
            @PathVariable Long parentId) {
        return ResponseEntity.ok(ApiResponse.success(parentService.getParent(parentId)));
    }

    // ──────────────────────── Browse Offerings ─────────────────────────── //

    @GetMapping("/api/offerings")
    @Operation(summary = "Get all available offerings",
            description = "Returns ACTIVE offerings. Use the 'timezone' query param " +
                    "to display session times in your local timezone (e.g. Asia/Kolkata). " +
                    "Defaults to UTC if not provided.")
    public ResponseEntity<ApiResponse<List<OfferingResponse>>> getAvailableOfferings(
            @Parameter(description = "IANA timezone (e.g. Asia/Kolkata, America/New_York)")
            @RequestParam(required = false) String timezone) {
        List<OfferingResponse> offerings = parentService.getAvailableOfferings(timezone);
        return ResponseEntity.ok(ApiResponse.success(offerings));
    }

    // ──────────────────────── Booking ──────────────────────────────────── //

    @PostMapping("/api/parents/{parentId}/bookings")
    @Operation(summary = "Book an offering",
            description = "Books the entire offering (all sessions). " +
                    "Rejects if any session conflicts with an existing confirmed booking. " +
                    "Concurrent booking requests are handled safely via pessimistic locking.")
    public ResponseEntity<ApiResponse<BookingResponse>> bookOffering(
            @PathVariable Long parentId,
            @Valid @RequestBody BookOfferingRequest request) {
        BookingResponse response = parentService.bookOffering(parentId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Offering booked successfully.", response));
    }

    @GetMapping("/api/parents/{parentId}/bookings")
    @Operation(summary = "Get all bookings for a parent",
            description = "Session times are displayed in the parent's registered timezone.")
    public ResponseEntity<ApiResponse<List<BookingResponse>>> getBookings(
            @PathVariable Long parentId) {
        List<BookingResponse> bookings = parentService.getBookings(parentId);
        return ResponseEntity.ok(ApiResponse.success(bookings));
    }
}
