package com.flightmanagement.api.repository;

import com.flightmanagement.api.model.Gate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GateRepository
        extends JpaRepository<Gate, Long> {

    List<Gate> findByAirport_Id(Long airportId);

}
