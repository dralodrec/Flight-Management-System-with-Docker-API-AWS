package com.flightmanagement.api.dto;

public record GateResponse(
        Long id,
        String gateNumber,
        String terminal,
        Long airportId,
        String airportCode
) {}
