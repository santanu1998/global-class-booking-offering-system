package com.undoschool.global_class_offering_booking_system.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class CreateOfferingRequest {

    @NotNull(message = "Course ID is required")
    private Long courseId;

    @NotBlank(message = "Offering name is required (e.g. Saturday Batch, Evening Batch)")
    private String name;

    private String description;

    @Min(value = 1, message = "Max capacity must be at least 1")
    private Integer maxCapacity;
}
