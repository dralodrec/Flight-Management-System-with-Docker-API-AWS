package com.flightmanagement.api.dto;

import com.flightmanagement.api.model.FlightStatus;
import java.time.Instant;

public record FlightResponse(
        Long id,
        String flightNumber,
        Long airlineId,
        Long aircraftId,
        Long originAirportId,
        Long destinationAirportId,
        Long departureGateId,
        Long arrivalGateId,
        Instant scheduledDeparture,
        Instant scheduledArrival,
        FlightStatus status,
        String airlineName,
        String aircraftModel,
        String originAirportCode,
        String destinationAirportCode,
        String departureGateNumber,
        String arrivalGateNumber
) {}
