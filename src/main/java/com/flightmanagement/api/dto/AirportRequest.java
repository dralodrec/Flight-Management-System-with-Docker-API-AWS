package com.flightmanagement.api.dto;

import jakarta.validation.constraints.*;

public record AirportRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String iataCode,
        @NotBlank @Size(max = 255) String city,
        @NotBlank @Size(max = 255) String country,
        @NotBlank @Size(max = 255) String timezone
) {}
