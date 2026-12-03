package com.flightmanagement.api.dto;

import jakarta.validation.constraints.*;
import com.flightmanagement.api.model.FlightStatus;
import java.time.Instant;

public record FlightRequest(
        @NotBlank @Size(max = 255) String flightNumber,
        @NotNull @Positive Long airlineId,
        @NotNull @Positive Long aircraftId,
        @NotNull @Positive Long originAirportId,
        @NotNull @Positive Long destinationAirportId,
        @Positive Long departureGateId,
        @Positive Long arrivalGateId,
        @NotNull Instant scheduledDeparture,
        @NotNull Instant scheduledArrival,
        @NotNull FlightStatus status
) {}
