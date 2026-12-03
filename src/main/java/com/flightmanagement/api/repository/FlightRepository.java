package com.flightmanagement.api.repository;

import com.flightmanagement.api.model.Flight;
import org.springframework.data.jpa.repository.JpaRepository;
import com.flightmanagement.api.model.FlightStatus;
import java.util.List;

public interface FlightRepository
        extends JpaRepository<Flight, Long> {

    List<Flight> findByDestinationAirport_IdOrderByScheduledArrivalAsc(
        Long airportId
    );

    List<Flight> findByOriginAirport_IdOrderByScheduledDepartureAsc(
        Long airportId
    );

    List<Flight> findByStatus(FlightStatus status);

    List<Flight> findByFlightNumberContainingIgnoreCase(
        String flightNumber
    );

}
