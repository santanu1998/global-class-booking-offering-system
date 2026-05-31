package com.undoschool.global_class_offering_booking_system.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class BookingResponse {
    private Long id;
    private Long parentId;
    private String parentName;
    private Long offeringId;
    private String offeringName;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    private String status;
    private List<SessionResponse> sessions;
    private String bookedAt;
}
