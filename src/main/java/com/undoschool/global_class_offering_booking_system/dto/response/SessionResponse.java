package com.undoschool.global_class_offering_booking_system.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SessionResponse {
    private Long id;
    private Long offeringId;
    private Long teacherId;

    /** ISO-8601 UTC, e.g. "2024-06-06T12:30:00Z" */
    private String startTimeUtc;

    /** ISO-8601 UTC, e.g. "2024-06-06T13:30:00Z" */
    private String endTimeUtc;

    /** ISO-8601 with offset, e.g. "2024-06-06T18:00:00+05:30" */
    private String startTimeLocal;

    /** ISO-8601 with offset, e.g. "2024-06-06T19:00:00+05:30" */
    private String endTimeLocal;

    /** IANA timezone used for the local display, e.g. "Asia/Kolkata" */
    private String displayTimezone;
}
