package com.flightmanagement.api.dto;

public record AirlineResponse(
        Long id,
        String name,
        String iataCode,
        String country
) {}
