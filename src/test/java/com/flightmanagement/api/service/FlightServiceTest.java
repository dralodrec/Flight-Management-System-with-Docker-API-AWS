package com.flightmanagement.api.service;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.model.*;
import com.flightmanagement.api.repository.*;
import com.flightmanagement.api.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FlightServiceTest {
    private FlightRepository flightRepository;
    private AirlineRepository airlineRepository;
    private AircraftRepository aircraftRepository;
    private AirportRepository airportRepository;
    private GateRepository gateRepository;
    private FlightService service;
    private static final Instant DEPARTURE = Instant.parse("2026-12-05T12:00:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-05T15:00:00Z");

    @BeforeEach
    void setUp() {
        flightRepository = mock(FlightRepository.class);
        airlineRepository = mock(AirlineRepository.class);
        aircraftRepository = mock(AircraftRepository.class);
        airportRepository = mock(AirportRepository.class);
        gateRepository = mock(GateRepository.class);
        service = new FlightService(flightRepository, airlineRepository, aircraftRepository, airportRepository, gateRepository);
    }

    private FlightRepository repository() { return flightRepository; }
    private FlightRequest request() { return new FlightRequest("Z9001", 10L, 30L, 20L, 21L, null, null, DEPARTURE, ARRIVAL, FlightStatus.SCHEDULED); }

    private void stubRelations() {
        Airline airline = new Airline();
        airline.setId(10L);
        airline.setName("Demo Airline");
        Aircraft aircraft = new Aircraft();
        aircraft.setId(30L);
        aircraft.setModel("A320");
        aircraft.setAirline(airline);
        Airport origin = new Airport();
        origin.setId(20L);
        origin.setIataCode("ZZZ");
        Airport destination = new Airport();
        destination.setId(21L);
        destination.setIataCode("ZZY");
        when(airlineRepository.findById(10L)).thenReturn(Optional.of(airline));
        when(aircraftRepository.findById(30L)).thenReturn(Optional.of(aircraft));
        when(airportRepository.findById(20L)).thenReturn(Optional.of(origin));
        when(airportRepository.findById(21L)).thenReturn(Optional.of(destination));
    }

    private void stubSave() {
        when(repository().saveAndFlush(any(Flight.class))).thenAnswer(invocation -> {
            Flight e = invocation.getArgument(0);
            if (e.getId() == null) e.setId(1L);
            return e;
        });
    }

    private Flight createEntity() {
        stubRelations();
        stubSave();
        service.create(request());
        var captor = org.mockito.ArgumentCaptor.forClass(Flight.class);
        verify(repository()).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void createsAndMapsResponse() {
        stubRelations();
        stubSave();
        FlightResponse response = service.create(request());
        assertEquals(1L, response.id());
        assertEquals("Z9001", response.flightNumber());
        verify(repository()).saveAndFlush(any(Flight.class));
    }

    @Test
    void readsExistingRecord() {
        Flight e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        assertEquals("Z9001", service.findById(1L).flightNumber());
    }

    @Test
    void listsRecords() {
        Flight e = createEntity();
        when(repository().findAll()).thenReturn(List.of(e));
        assertEquals(1, service.findAll().size());
        assertEquals("Z9001", service.findAll().get(0).flightNumber());
    }

    @Test
    void missingRecordThrowsNotFound() {
        when(repository().findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void updatesRecord() {
        Flight e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        FlightResponse response = service.update(1L, new FlightRequest("Z9002", 10L, 30L, 20L, 21L, null, null, DEPARTURE, ARRIVAL, FlightStatus.SCHEDULED));
        assertEquals(1L, response.id());
        assertEquals("Z9002", response.flightNumber());
        verify(repository(), times(2)).saveAndFlush(any(Flight.class));
    }

    @Test
    void deletesRecordAndFlushes() {
        Flight e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        service.delete(1L);
        verify(repository()).delete(e);
        verify(repository()).flush();
    }

    @Test
    void arrivalBeforeDepartureIsRejected() {
        stubRelations();
        FlightRequest request = new FlightRequest("Z9001", 10L, 30L, 20L, 21L,
                null, null, ARRIVAL, DEPARTURE, FlightStatus.SCHEDULED);
        assertThrows(InvalidRequestException.class, () -> service.create(request));
        verify(repository(), never()).saveAndFlush(any());
    }

    @Test
    void identicalAirportsAreRejected() {
        stubRelations();
        FlightRequest request = new FlightRequest("Z9001", 10L, 30L, 20L, 20L,
                null, null, DEPARTURE, ARRIVAL, FlightStatus.SCHEDULED);
        assertThrows(InvalidRequestException.class, () -> service.create(request));
        verify(repository(), never()).saveAndFlush(any());
    }

    @Test
    void wrongAirlineIsRejected() {
        stubRelations();
        Airline other = new Airline();
        other.setId(99L);
        Aircraft aircraft = new Aircraft();
        aircraft.setId(30L);
        aircraft.setAirline(other);
        when(aircraftRepository.findById(30L)).thenReturn(Optional.of(aircraft));
        assertThrows(InvalidRequestException.class, () -> service.create(request()));
        verify(repository(), never()).saveAndFlush(any());
    }

    @Test
    void wrongDepartureGateIsRejected() {
        stubRelations();
        Airport wrong = new Airport();
        wrong.setId(21L);
        Gate gate = new Gate();
        gate.setId(40L);
        gate.setAirport(wrong);
        when(gateRepository.findById(40L)).thenReturn(Optional.of(gate));
        FlightRequest request = new FlightRequest("Z9001", 10L, 30L, 20L, 21L,
                40L, null, DEPARTURE, ARRIVAL, FlightStatus.SCHEDULED);
        assertThrows(InvalidRequestException.class, () -> service.create(request));
        verify(repository(), never()).saveAndFlush(any());
    }

    @Test
    void arrivalsAndDeparturesUseCorrectAirportQueries() {
        Flight e = createEntity();
        when(repository().findByDestinationAirport_IdOrderByScheduledArrivalAsc(21L)).thenReturn(List.of(e));
        when(repository().findByOriginAirport_IdOrderByScheduledDepartureAsc(20L)).thenReturn(List.of(e));
        assertEquals("Z9001", service.arrivals(21L).get(0).flightNumber());
        assertEquals("Z9001", service.departures(20L).get(0).flightNumber());
    }

    @Test
    void combinedStatusAndFlightNumberFilter() {
        Flight e = createEntity();
        when(repository().findByStatus(FlightStatus.SCHEDULED)).thenReturn(List.of(e));
        assertEquals(1, service.search(FlightStatus.SCHEDULED, "z9").size());
        assertTrue(service.search(FlightStatus.SCHEDULED, "NOTFOUND").isEmpty());
    }

}
