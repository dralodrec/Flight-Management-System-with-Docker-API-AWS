package com.flightmanagement.api.controller;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.service.AircraftService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/aircraft")
public class AircraftController {
    private final AircraftService service;

    public AircraftController(AircraftService service) {
        this.service = service;
    }

    @GetMapping
    public List<AircraftResponse> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public AircraftResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<AircraftResponse> create(@Valid @RequestBody AircraftRequest request) {
        AircraftResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/aircraft/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public AircraftResponse update(@PathVariable("id") Long id, @Valid @RequestBody AircraftRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
