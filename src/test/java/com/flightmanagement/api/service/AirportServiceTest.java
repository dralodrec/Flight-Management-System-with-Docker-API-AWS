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

class AirportServiceTest {
    private AirportRepository airportRepository;
    private AirportService service;
    private static final Instant DEPARTURE = Instant.parse("2026-12-05T12:00:00Z");
    private static final Instant ARRIVAL = Instant.parse("2026-12-05T15:00:00Z");

    @BeforeEach
    void setUp() {
        airportRepository = mock(AirportRepository.class);
        service = new AirportService(airportRepository);
    }

    private AirportRepository repository() { return airportRepository; }
    private AirportRequest request() { return new AirportRequest("Demo Airport", "ZZZ", "Demo City", "Canada", "UTC"); }

    private void stubRelations() {

    }

    private void stubSave() {
        when(repository().saveAndFlush(any(Airport.class))).thenAnswer(invocation -> {
            Airport e = invocation.getArgument(0);
            if (e.getId() == null) e.setId(1L);
            return e;
        });
    }

    private Airport createEntity() {
        stubRelations();
        stubSave();
        service.create(request());
        var captor = org.mockito.ArgumentCaptor.forClass(Airport.class);
        verify(repository()).saveAndFlush(captor.capture());
        return captor.getValue();
    }

    @Test
    void createsAndMapsResponse() {
        stubRelations();
        stubSave();
        AirportResponse response = service.create(request());
        assertEquals(1L, response.id());
        assertEquals("Demo Airport", response.name());
        verify(repository()).saveAndFlush(any(Airport.class));
    }

    @Test
    void readsExistingRecord() {
        Airport e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        assertEquals("Demo Airport", service.findById(1L).name());
    }

    @Test
    void listsRecords() {
        Airport e = createEntity();
        when(repository().findAll()).thenReturn(List.of(e));
        assertEquals(1, service.findAll().size());
        assertEquals("Demo Airport", service.findAll().get(0).name());
    }

    @Test
    void missingRecordThrowsNotFound() {
        when(repository().findById(999L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.findById(999L));
    }

    @Test
    void updatesRecord() {
        Airport e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        AirportResponse response = service.update(1L, new AirportRequest("Updated Airport", "ZZZ", "Demo City", "Canada", "UTC"));
        assertEquals(1L, response.id());
        assertEquals("Updated Airport", response.name());
        verify(repository(), times(2)).saveAndFlush(any(Airport.class));
    }

    @Test
    void deletesRecordAndFlushes() {
        Airport e = createEntity();
        when(repository().findById(1L)).thenReturn(Optional.of(e));
        service.delete(1L);
        verify(repository()).delete(e);
        verify(repository()).flush();
    }

    @Test
    void invalidTimezoneIsRejected() {
        assertThrows(InvalidRequestException.class, () -> service.create(
                new AirportRequest("Demo", "ZZZ", "City", "Canada", "Not/A_Zone")));
        verify(repository(), never()).saveAndFlush(any());
    }

}
