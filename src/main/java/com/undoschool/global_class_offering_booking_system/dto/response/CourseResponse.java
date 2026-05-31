package com.undoschool.global_class_offering_booking_system.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CourseResponse {
    private Long id;
    private String name;
    private String description;
    private Long teacherId;
    private String teacherName;
    private String createdAt;
}
