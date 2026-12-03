package com.flightmanagement.api.controller;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.service.FlightService;
import com.flightmanagement.api.model.FlightStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/flights")
public class FlightController {
    private final FlightService service;

    public FlightController(FlightService service) {
        this.service = service;
    }

    @GetMapping
    public List<FlightResponse> findAll(@RequestParam(name = "status", required = false) FlightStatus status,
                                        @RequestParam(name = "flightNumber", required = false) String flightNumber) {
        return service.search(status, flightNumber);
    }

    @GetMapping("/arrivals")
    public List<FlightResponse> arrivals(@RequestParam("airportId") Long airportId) {
        return service.arrivals(airportId);
    }

    @GetMapping("/departures")
    public List<FlightResponse> departures(@RequestParam("airportId") Long airportId) {
        return service.departures(airportId);
    }

    @GetMapping("/{id}")
    public FlightResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<FlightResponse> create(@Valid @RequestBody FlightRequest request) {
        FlightResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/flights/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public FlightResponse update(@PathVariable("id") Long id, @Valid @RequestBody FlightRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
