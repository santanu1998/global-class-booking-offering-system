package com.undoschool.global_class_offering_booking_system.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ParentResponse {
    private Long id;
    private String name;
    private String email;
    private String timezone;
    private String createdAt;
}
