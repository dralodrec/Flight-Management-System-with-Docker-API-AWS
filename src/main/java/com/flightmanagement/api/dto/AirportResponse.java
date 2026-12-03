package com.flightmanagement.api.dto;

public record AirportResponse(
        Long id,
        String name,
        String iataCode,
        String city,
        String country,
        String timezone
) {}
