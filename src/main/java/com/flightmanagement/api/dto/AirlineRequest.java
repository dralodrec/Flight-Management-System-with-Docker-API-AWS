package com.flightmanagement.api.dto;

import jakarta.validation.constraints.*;

public record AirlineRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Pattern(regexp = "[A-Z0-9]{2}") String iataCode,
        @NotBlank @Size(max = 255) String country
) {}
