package com.undoschool.global_class_offering_booking_system.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class BookOfferingRequest {

    @NotNull(message = "Offering ID is required")
    private Long offeringId;
}
