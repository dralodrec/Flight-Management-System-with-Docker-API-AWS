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
public class AirlineService {
    private final AirlineRepository airlineRepository;

    public AirlineService(AirlineRepository airlineRepository) {
        this.airlineRepository = airlineRepository;
    }

    public List<AirlineResponse> findAll() {
        return airlineRepository.findAll().stream().map(this::toResponse).toList();
    }

    public AirlineResponse findById(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public AirlineResponse create(AirlineRequest request) {
        Airline e = new Airline();
        apply(e, request);
        return toResponse(airlineRepository.saveAndFlush(e));
    }

    @Transactional
    public AirlineResponse update(Long id, AirlineRequest request) {
        Airline e = require(id);
        apply(e, request);
        return toResponse(airlineRepository.saveAndFlush(e));
    }

    @Transactional
    public void delete(Long id) {
        airlineRepository.delete(require(id));
        airlineRepository.flush();
    }

    private Airline require(Long id) {
        return airlineRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Airline", id));
    }

    private void apply(Airline e, AirlineRequest request) {
        e.setName(request.name());
        e.setIataCode(request.iataCode());
        e.setCountry(request.country());
    }

    private AirlineResponse toResponse(Airline e) {
        return new AirlineResponse(
                e.getId(),
                e.getName(),
                e.getIataCode(),
                e.getCountry()
        );
    }
}
