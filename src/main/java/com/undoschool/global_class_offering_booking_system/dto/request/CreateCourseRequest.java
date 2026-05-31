package com.undoschool.global_class_offering_booking_system.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateCourseRequest {

    @NotBlank(message = "Course name is required")
    private String name;

    private String description;
}
