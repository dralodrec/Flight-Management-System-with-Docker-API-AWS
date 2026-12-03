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
public class AircraftService {
    private final AircraftRepository aircraftRepository;
    private final AirlineRepository airlineRepository;
    private final FlightRepository flightRepository;

    public AircraftService(AircraftRepository aircraftRepository, AirlineRepository airlineRepository, FlightRepository flightRepository) {
        this.aircraftRepository = aircraftRepository;
        this.airlineRepository = airlineRepository;
        this.flightRepository = flightRepository;
    }

    public List<AircraftResponse> findAll() {
        return aircraftRepository.findAll().stream().map(this::toResponse).toList();
    }

    public AircraftResponse findById(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public AircraftResponse create(AircraftRequest request) {
        Aircraft e = new Aircraft();
        apply(e, request);
        return toResponse(aircraftRepository.saveAndFlush(e));
    }

    @Transactional
    public AircraftResponse update(Long id, AircraftRequest request) {
        Aircraft e = require(id);
        if (!e.getAirline().getId().equals(request.airlineId()) && flightRepository.findAll().stream().anyMatch(f -> id.equals(f.getAircraft().getId()))) {
            throw new InvalidRequestException("Cannot change the airline of a aircraft referenced by a flight.");
        }
        apply(e, request);
        return toResponse(aircraftRepository.saveAndFlush(e));
    }

    @Transactional
    public void delete(Long id) {
        aircraftRepository.delete(require(id));
        aircraftRepository.flush();
    }

    private Aircraft require(Long id) {
        return aircraftRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Aircraft", id));
    }

    private void apply(Aircraft e, AircraftRequest request) {
        e.setRegistrationNumber(request.registrationNumber());
        e.setManufacturer(request.manufacturer());
        e.setModel(request.model());
        e.setCapacity(request.capacity());
        e.setAirline(airlineRepository.findById(request.airlineId()).orElseThrow(() -> new ResourceNotFoundException("Airline", request.airlineId())));
    }

    private AircraftResponse toResponse(Aircraft e) {
        return new AircraftResponse(
                e.getId(),
                e.getRegistrationNumber(),
                e.getManufacturer(),
                e.getModel(),
                e.getCapacity(),
                e.getAirline().getId(),
                e.getAirline().getName()
        );
    }
}
