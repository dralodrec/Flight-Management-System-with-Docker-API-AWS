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

class AircraftServiceTest {
    private AircraftRepository aircraftRepository;
    private AirlineRepository airlineRepository;
    private FlightRepository flightRepository;
    private AircraftService service;
    private static final Instant DEPARTURE = Instant.parse("2026-12-05T12:00:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-05T15:00:00Z");

    @BeforeEach
    void setUp() {
        aircraftRepository = mock(AircraftRepository.class);
        airlineRepository = mock(AirlineRepository.class);
        flightRepository = mock(FlightRepository.class);
        service = new AircraftService(aircraftRepository, airlineRepository, flightRepository);
    }

    private AircraftRepository repository() { return aircraftRepository; }
    private AircraftRequest request() { return new AircraftRequest("DEMO-01", "Airbus", "A320", 150, 10L); }

    private void stubRelations() {
        Airline airline = new Airline();
        airline.setId(10L);
        airline.setName("Demo Airline");
        when(airlineRepository.findById(10L)).thenReturn(Optional.of(airline));
    }

    private void stubSave() {
        when(repository().saveAndFlush(any(Aircraft.class))).thenAnswer(invocation -> {
            Aircraft e = invocation.getArgument(0);
            if (e.getId() == null) e.setId(1L);
            return e;
        });
    }

    private Aircraft createEntity() {
        stubRelations();
        stubSave();
        service.create(request());
        var captor = org.mockito.ArgumentCaptor.forClass(Aircraft.class);
        verify(repository()).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void createsAndMapsResponse() {
        stubRelations();
        stubSave();
        AircraftResponse response = service.create(request());
        assertEquals(1L, response.id());
        assertEquals("DEMO-01", response.registrationNumber());
        verify(repository()).saveAndFlush(any(Aircraft.class));
    }

    @Test
    void readsExistingRecord() {
        Aircraft e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        assertEquals("DEMO-01", service.findById(1L).registrationNumber());
    }

    @Test
    void listsRecords() {
        Aircraft e = createEntity();
        when(repository().findAll()).thenReturn(List.of(e));
        assertEquals(1, service.findAll().size());
        assertEquals("DEMO-01", service.findAll().get(0).registrationNumber());
    }

    @Test
    void missingRecordThrowsNotFound() {
        when(repository().findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void updatesRecord() {
        Aircraft e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        AircraftResponse response = service.update(1L, new AircraftRequest("DEMO-02", "Airbus", "A320", 150, 10L));
        assertEquals(1L, response.id());
        assertEquals("DEMO-02", response.registrationNumber());
        verify(repository(), times(2)).saveAndFlush(any(Aircraft.class));
    }

    @Test
    void deletesRecordAndFlushes() {
        Aircraft e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        service.delete(1L);
        verify(repository()).delete(e);
        verify(repository()).flush();
    }

    @Test
    void missingRelatedRecordIsRejected() {
        when(airlineRepository.findById(10L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.create(request()));
        verify(repository(), never()).saveAndFlush(any());
    }

}
