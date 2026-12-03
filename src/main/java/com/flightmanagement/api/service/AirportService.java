package com.flightmanagement.api.service;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.model.*;
import com.flightmanagement.api.repository.*;
import com.flightmanagement.api.exception.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AirportService {
    private final AirportRepository airportRepository;

    public AirportService(AirportRepository airportRepository) {
        this.airportRepository = airportRepository;
    }

    public List<AirportResponse> findAll() {
        return airportRepository.findAll().stream().map(this::toResponse).toList();
    }

    public AirportResponse findById(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public AirportResponse create(AirportRequest request) {
        Airport e = new Airport();
        apply(e, request);
        return toResponse(airportRepository.saveAndFlush(e));
    }

    @Transactional
    public AirportResponse update(Long id, AirportRequest request) {
        Airport e = require(id);
        apply(e, request);
        return toResponse(airportRepository.saveAndFlush(e));
    }

    @Transactional
    public void delete(Long id) {
        airportRepository.delete(require(id));
        airportRepository.flush();
    }

    private Airport require(Long id) {
        return airportRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Airport", id));
    }

    private void apply(Airport e, AirportRequest request) {
        e.setName(request.name());
        e.setIataCode(request.iataCode());
        e.setCity(request.city());
        e.setCountry(request.country());
        e.setTimezone(request.timezone());
        try {
            java.time.ZoneId.of(e.getTimezone());
        } catch (java.time.DateTimeException ex) {
            throw new InvalidRequestException("timezone must be a valid IANA timezone or UTC.");
        }
    }

    private AirportResponse toResponse(Airport e) {
        return new AirportResponse(
                e.getId(),
                e.getName(),
                e.getIataCode(),
                e.getCity(),
                e.getCountry(),
                e.getTimezone()
        );
    }
}
