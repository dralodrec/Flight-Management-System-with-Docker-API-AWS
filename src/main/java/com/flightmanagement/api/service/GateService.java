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
public class GateService {
    private final GateRepository gateRepository;
    private final AirportRepository airportRepository;
    private final FlightRepository flightRepository;

    public GateService(GateRepository gateRepository, AirportRepository airportRepository, FlightRepository flightRepository) {
        this.gateRepository = gateRepository;
        this.airportRepository = airportRepository;
        this.flightRepository = flightRepository;
    }

    public List<GateResponse> findAll() {
        return gateRepository.findAll().stream().map(this::toResponse).toList();
    }

    public GateResponse findById(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public GateResponse create(GateRequest request) {
        Gate e = new Gate();
        apply(e, request);
        return toResponse(gateRepository.saveAndFlush(e));
    }

    @Transactional
    public GateResponse update(Long id, GateRequest request) {
        Gate e = require(id);
        if (!e.getAirport().getId().equals(request.airportId()) && flightRepository.findAll().stream().anyMatch(f -> (f.getDepartureGate() != null && id.equals(f.getDepartureGate().getId())) || (f.getArrivalGate() != null && id.equals(f.getArrivalGate().getId())))) {
            throw new InvalidRequestException("Cannot change the airport of a gate referenced by a flight.");
        }
        apply(e, request);
        return toResponse(gateRepository.saveAndFlush(e));
    }

    @Transactional
    public void delete(Long id) {
        gateRepository.delete(require(id));
        gateRepository.flush();
    }

    public List<GateResponse> findByAirport(Long airportId) {
        return gateRepository.findByAirport_Id(airportId).stream().map(this::toResponse).toList();
    }

    private Gate require(Long id) {
        return gateRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Gate", id));
    }

    private void apply(Gate e, GateRequest request) {
        e.setGateNumber(request.gateNumber());
        e.setTerminal(request.terminal());
        e.setAirport(airportRepository.findById(request.airportId()).orElseThrow(() -> new ResourceNotFoundException("Airport", request.airportId())));
    }

    private GateResponse toResponse(Gate e) {
        return new GateResponse(
                e.getId(),
                e.getGateNumber(),
                e.getTerminal(),
                e.getAirport().getId(),
                e.getAirport().getIataCode()
        );
    }
}
