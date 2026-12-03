package com.flightmanagement.api.controller;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.service.AirlineService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/airlines")
public class AirlineController {
    private final AirlineService service;

    public AirlineController(AirlineService service) {
        this.service = service;
    }

    @GetMapping
    public List<AirlineResponse> findAll() { return service.findAll(); }

    @GetMapping("/{id}")
    public AirlineResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<AirlineResponse> create(@Valid @RequestBody AirlineRequest request) {
        AirlineResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/airlines/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public AirlineResponse update(@PathVariable("id") Long id, @Valid @RequestBody AirlineRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
