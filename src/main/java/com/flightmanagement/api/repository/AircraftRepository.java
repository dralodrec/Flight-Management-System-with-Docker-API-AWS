package com.flightmanagement.api.repository;

import com.flightmanagement.api.model.Aircraft;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AircraftRepository
        extends JpaRepository<Aircraft, Long> {

}
