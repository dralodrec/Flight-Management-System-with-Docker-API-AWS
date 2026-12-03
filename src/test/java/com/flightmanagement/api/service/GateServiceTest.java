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

class GateServiceTest {
    private GateRepository gateRepository;
    private AirportRepository airportRepository;
    private FlightRepository flightRepository;
    private GateService service;
    private static final Instant DEPARTURE = Instant.parse("2026-12-05T12:00:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-05T15:00:00Z");

    @BeforeEach
    void setUp() {
        gateRepository = mock(GateRepository.class);
        airportRepository = mock(AirportRepository.class);
        flightRepository = mock(FlightRepository.class);
        service = new GateService(gateRepository, airportRepository, flightRepository);
    }

    private GateRepository repository() { return gateRepository; }
    private GateRequest request() { return new GateRequest("A1", "1", 20L); }

    private void stubRelations() {
        Airport airport = new Airport();
        airport.setId(20L);
        airport.setIataCode("ZZZ");
        when(airportRepository.findById(20L)).thenReturn(Optional.of(airport));
    }

    private void stubSave() {
        when(repository().saveAndFlush(any(Gate.class))).thenAnswer(invocation -> {
            Gate e = invocation.getArgument(0);
            if (e.getId() == null) e.setId(1L);
            return e;
        });
    }

    private Gate createEntity() {
        stubRelations();
        stubSave();
        service.create(request());
        var captor = org.mockito.ArgumentCaptor.forClass(Gate.class);
        verify(repository()).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void createsAndMapsResponse() {
        stubRelations();
        stubSave();
        GateResponse response = service.create(request());
        assertEquals(1L, response.id());
        assertEquals("A1", response.gateNumber());
        verify(repository()).saveAndFlush(any(Gate.class));
    }

    @Test
    void readsExistingRecord() {
        Gate e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        assertEquals("A1", service.findById(1L).gateNumber());
    }

    @Test
    void listsRecords() {
        Gate e = createEntity();
        when(repository().findAll()).thenReturn(List.of(e));
        assertEquals(1, service.findAll().size());
        assertEquals("A1", service.findAll().get(0).gateNumber());
    }

    @Test
    void missingRecordThrowsNotFound() {
        when(repository().findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void updatesRecord() {
        Gate e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        GateResponse response = service.update(1L, new GateRequest("B2", "1", 20L));
        assertEquals(1L, response.id());
        assertEquals("B2", response.gateNumber());
        verify(repository(), times(2)).saveAndFlush(any(Gate.class));
    }

    @Test
    void deletesRecordAndFlushes() {
        Gate e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        service.delete(1L);
        verify(repository()).delete(e);
        verify(repository()).flush();
    }

    @Test
    void filtersGatesByAirport() {
        Gate e = createEntity();
        when(repository().findByAirport_Id(20L)).thenReturn(List.of(e));
        assertEquals("A1", service.findByAirport(20L).get(0).gateNumber());
    }

    @Test
    void missingRelatedRecordIsRejected() {
        when(airportRepository.findById(20L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(request()));
        verify(repository(), never()).saveAndFlush(any());
    }

}
