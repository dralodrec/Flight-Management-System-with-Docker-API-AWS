package com.flightmanagement.api.dto;

public record AircraftResponse(
        Long id,
        String registrationNumber,
        String manufacturer,
        String model,
        Integer capacity,
        Long airlineId,
        String airlineName
) {}
