package com.flightmanagement.api.controller;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.service.AirportService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/airports")
public class AirportController {
    private final AirportService service;

    public AirportController(AirportService service) {
        this.service = service;
    }

    @GetMapping
    public List<AirportResponse> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public AirportResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<AirportResponse> create(@Valid @RequestBody AirportRequest request) {
        AirportResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/airports/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public AirportResponse update(@PathVariable("id") Long id, @Valid @RequestBody AirportRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
