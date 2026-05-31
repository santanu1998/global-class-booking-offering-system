package com.undoschool.global_class_offering_booking_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AddSessionRequest {

    /**
     * Session start datetime in the teacher's local timezone.
     * Format: yyyy-MM-ddTHH:mm:ss  (e.g. "2024-06-06T18:00:00")
     * The service will convert this to UTC before storing.
     */
    @NotBlank(message = "Start datetime is required")
    @Pattern(
            regexp = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}",
            message = "Start datetime must be in format yyyy-MM-ddTHH:mm:ss"
    )
    private String startDateTime;

    /**
     * Session end datetime in the teacher's local timezone.
     * Format: yyyy-MM-ddTHH:mm:ss  (e.g. "2024-06-06T19:00:00")
     */
    @NotBlank(message = "End datetime is required")
    @Pattern(
            regexp = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}",
            message = "End datetime must be in format yyyy-MM-ddTHH:mm:ss"
    )
    private String endDateTime;
}
