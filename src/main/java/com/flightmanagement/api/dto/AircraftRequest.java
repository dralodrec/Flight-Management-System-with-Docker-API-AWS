package com.flightmanagement.api.dto;

import jakarta.validation.constraints.*;

public record AircraftRequest(
        @NotBlank @Size(max = 255) String registrationNumber,
        @NotBlank @Size(max = 255) String manufacturer,
        @NotBlank @Size(max = 255) String model,
        @NotNull @Positive Integer capacity,
        @NotNull @Positive Long airlineId
) {}
