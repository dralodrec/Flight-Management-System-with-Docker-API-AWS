package com.flightmanagement.api.controller;

import com.flightmanagement.api.dto.*;
import com.flightmanagement.api.service.GateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/gates")
public class GateController {
    private final GateService service;

    public GateController(GateService service) {
        this.service = service;
    }

    @GetMapping
    public List<GateResponse> findAll(@RequestParam(name = "airportId", required = false) Long airportId) {
        return airportId == null ? service.findAll() : service.findByAirport(airportId);
    }

    @GetMapping("/{id}")
    public GateResponse findById(@PathVariable("id") Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<GateResponse> create(@Valid @RequestBody GateRequest request) {
        GateResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/api/gates/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    public GateResponse update(@PathVariable("id") Long id, @Valid @RequestBody GateRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
