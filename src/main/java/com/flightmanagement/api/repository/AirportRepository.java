package com.flightmanagement.api.repository;

import com.flightmanagement.api.model.Airport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AirportRepository
        extends JpaRepository<Airport, Long> {

}
