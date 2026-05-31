package com.undoschool.global_class_offering_booking_system.config;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Global Class Offering Booking System API")
                        .version("1.0.0")
                        .description("""
                                Backend service for a global live-learning platform.
                                
                                Features:
                                - Teacher APIs: Create courses, offerings, and sessions
                                - Parent APIs: View and book offerings
                                - Timezone-aware session times (stored in UTC, displayed in local timezone)
                                - Time-conflict detection to prevent overlapping bookings
                                - Concurrency-safe booking with pessimistic locking
                                """)
                        .contact(new Contact()
                                .name("UndoSchool Backend")
                                .email("hr@undoschool.com")))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("Local Development")
                ));
    }
}
