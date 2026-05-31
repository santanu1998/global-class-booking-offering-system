package com.undoschool.global_class_offering_booking_system.dto.response;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class OfferingResponse {
    private Long id;
    private Long courseId;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    private String name;
    private String description;
    private Integer maxCapacity;
    private Integer currentEnrollment;
    private String status;
    private List<SessionResponse> sessions;
    private String createdAt;
}
