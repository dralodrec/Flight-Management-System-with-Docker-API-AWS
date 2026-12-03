package com.flightmanagement.api.dto;

import jakarta.validation.constraints.*;

public record GateRequest(
        @NotBlank @Size(max = 255) String gateNumber,
        @NotBlank @Size(max = 255) String terminal,
        @NotNull @Positive Long airportId
) {}
