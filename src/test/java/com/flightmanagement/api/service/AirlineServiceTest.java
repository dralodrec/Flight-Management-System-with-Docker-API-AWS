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

class AirlineServiceTest {
    private AirlineRepository airlineRepository;
    private AirlineService service;
    private static final Instant DEPARTURE = Instant.parse("2026-12-05T12:00:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-05T15:00:00Z");

    @BeforeEach
    void setUp() {
        airlineRepository = mock(AirlineRepository.class);
        service = new AirlineService(airlineRepository);
    }

    private AirlineRepository repository() { return airlineRepository; }
    private AirlineRequest request() { return new AirlineRequest("Demo Airline", "Z9", "Canada"); }

    private void stubRelations() {

    }

    private void stubSave() {
        when(repository().saveAndFlush(any(Airline.class))).thenAnswer(invocation -> {
            Airline e = invocation.getArgument(0);
            if (e.getId() == null) e.setId(1L);
            return e;
        });
    }

    private Airline createEntity() {
        stubRelations();
        stubSave();
        service.create(request());
        var captor = org.mockito.ArgumentCaptor.forClass(Airline.class);
        verify(repository()).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void createsAndMapsResponse() {
        stubRelations();
        stubSave();
        AirlineResponse response = service.create(request());
        assertEquals(1L, response.id());
        assertEquals("Demo Airline", response.name());
        verify(repository()).saveAndFlush(any(Airline.class));
    }

    @Test
    void readsExistingRecord() {
        Airline e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        assertEquals("Demo Airline", service.findById(1L).name());
    }

    @Test
    void listsRecords() {
        Airline e = createEntity();
        when(repository().findAll()).thenReturn(List.of(e));
        assertEquals(1, service.findAll().size());
        assertEquals("Demo Airline", service.findAll().get(0).name());
    }

    @Test
    void missingRecordThrowsNotFound() {
        when(repository().findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void updatesRecord() {
        Airline e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        AirlineResponse response = service.update(1L, new AirlineRequest("Updated Airline", "Z9", "Canada"));
        assertEquals(1L, response.id());
        assertEquals("Updated Airline", response.name());
        verify(repository(), times(2)).saveAndFlush(any(Airline.class));
    }

    @Test
    void deletesRecordAndFlushes() {
        Airline e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        service.delete(1L);
        verify(repository()).delete(e);
        verify(repository()).flush();
    }

}
