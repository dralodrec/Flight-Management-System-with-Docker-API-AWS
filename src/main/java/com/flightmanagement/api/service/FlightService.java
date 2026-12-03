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
public class FlightService {
    private final FlightRepository flightRepository;
    private final AirlineRepository airlineRepository;
    private final AircraftRepository aircraftRepository;
    private final AirportRepository airportRepository;
    private final GateRepository gateRepository;

    public FlightService(FlightRepository flightRepository, AirlineRepository airlineRepository, AircraftRepository aircraftRepository, AirportRepository airportRepository, GateRepository gateRepository) {
        this.flightRepository = flightRepository;
        this.airlineRepository = airlineRepository;
        this.aircraftRepository = aircraftRepository;
        this.airportRepository = airportRepository;
        this.gateRepository = gateRepository;
    }

    public List<FlightResponse> findAll() {
        return flightRepository.findAll().stream().map(this::toResponse).toList();
    }

    public FlightResponse findById(Long id) {
        return toResponse(require(id));
    }

    @Transactional
    public FlightResponse create(FlightRequest request) {
        Flight e = new Flight();
        apply(e, request);
        return toResponse(flightRepository.saveAndFlush(e));
    }

    @Transactional
    public FlightResponse update(Long id, FlightRequest request) {
        Flight e = require(id);
        apply(e, request);
        return toResponse(flightRepository.saveAndFlush(e));
    }

    @Transactional
    public void delete(Long id) {
        flightRepository.delete(require(id));
        flightRepository.flush();
    }

    public List<FlightResponse> arrivals(Long airportId) {
        return flightRepository.findByDestinationAirport_IdOrderByScheduledArrivalAsc(airportId)
                .stream().map(this::toResponse).toList();
    }

    public List<FlightResponse> departures(Long airportId) {
        return flightRepository.findByOriginAirport_IdOrderByScheduledDepartureAsc(airportId)
                .stream().map(this::toResponse).toList();
    }

    public List<FlightResponse> search(FlightStatus status, String flightNumber) {
        List<Flight> flights = status != null ? flightRepository.findByStatus(status)
                : flightNumber != null ? flightRepository.findByFlightNumberContainingIgnoreCase(flightNumber)
                : flightRepository.findAll();
        return flights.stream()
                .filter(f -> flightNumber == null || f.getFlightNumber().toLowerCase(java.util.Locale.ROOT)
                        .contains(flightNumber.toLowerCase(java.util.Locale.ROOT)))
                .map(this::toResponse).toList();
    }

    private Flight require(Long id) {
        return flightRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Flight", id));
    }

    private void apply(Flight e, FlightRequest request) {
        e.setFlightNumber(request.flightNumber());
        e.setAirline(airlineRepository.findById(request.airlineId()).orElseThrow(() -> new ResourceNotFoundException("Airline", request.airlineId())));
        e.setAircraft(aircraftRepository.findById(request.aircraftId()).orElseThrow(() -> new ResourceNotFoundException("Aircraft", request.aircraftId())));
        e.setOriginAirport(airportRepository.findById(request.originAirportId()).orElseThrow(() -> new ResourceNotFoundException("Airport", request.originAirportId())));
        e.setDestinationAirport(airportRepository.findById(request.destinationAirportId()).orElseThrow(() -> new ResourceNotFoundException("Airport", request.destinationAirportId())));
        e.setDepartureGate(request.departureGateId() == null ? null : gateRepository.findById(request.departureGateId()).orElseThrow(() -> new ResourceNotFoundException("Gate", request.departureGateId())));
        e.setArrivalGate(request.arrivalGateId() == null ? null : gateRepository.findById(request.arrivalGateId()).orElseThrow(() -> new ResourceNotFoundException("Gate", request.arrivalGateId())));
        e.setScheduledDeparture(request.scheduledDeparture());
        e.setScheduledArrival(request.scheduledArrival());
        e.setStatus(request.status());
        if (e.getOriginAirport().getId().equals(e.getDestinationAirport().getId())) {
            throw new InvalidRequestException("Origin and destination airports must differ.");
        }
        if (!e.getScheduledArrival().isAfter(e.getScheduledDeparture())) {
            throw new InvalidRequestException("Arrival must be after departure.");
        }
        if (!e.getAircraft().getAirline().getId().equals(e.getAirline().getId())) {
            throw new InvalidRequestException("Aircraft must belong to the selected airline.");
        }
        if (e.getDepartureGate() != null && !e.getDepartureGate().getAirport().getId().equals(e.getOriginAirport().getId())) {
            throw new InvalidRequestException("Departure gate must belong to the origin airport.");
        }
        if (e.getArrivalGate() != null && !e.getArrivalGate().getAirport().getId().equals(e.getDestinationAirport().getId())) {
            throw new InvalidRequestException("Arrival gate must belong to the destination airport.");
        }
    }

    private FlightResponse toResponse(Flight e) {
        return new FlightResponse(
                e.getId(),
                e.getFlightNumber(),
                e.getAirline().getId(),
                e.getAircraft().getId(),
                e.getOriginAirport().getId(),
                e.getDestinationAirport().getId(),
                e.getDepartureGate() == null ? null : e.getDepartureGate().getId(),
                e.getArrivalGate() == null ? null : e.getArrivalGate().getId(),
                e.getScheduledDeparture(),
                e.getScheduledArrival(),
                e.getStatus(),
                e.getAirline().getName(),
                e.getAircraft().getModel(),
                e.getOriginAirport().getIataCode(),
                e.getDestinationAirport().getIataCode(),
                e.getDepartureGate() == null ? null : e.getDepartureGate().getGateNumber(),
                e.getArrivalGate() == null ? null : e.getArrivalGate().getGateNumber()
        );
    }
}
