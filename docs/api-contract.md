# Flight Management System — proposed API contract

Base URL: `http://localhost:8080/api` (development). React uses an environment-specific base URL. No database passwords belong in React.

All five resources support GET collection, GET by ID, POST collection, PUT by ID (full replacement), DELETE by ID.

| Resource | Path | Request JSON example |
|---|---|---|
| Airport | `/airports` | `{"name":"St. John's International","iataCode":"YYT","city":"St. John's","country":"Canada","timezone":"America/St_Johns"}` |
| Airline | `/airlines` | `{"name":"Air Canada","iataCode":"AC","country":"Canada"}` |
| Aircraft | `/aircraft` | `{"registrationNumber":"DEMO-001","manufacturer":"Airbus","model":"A320","capacity":150,"airlineId":1}` |
| Gate | `/gates` | `{"gateNumber":"A2","terminal":"1","airportId":1}` |
| Flight | `/flights` | See below |

All IDs are numeric. Create referenced records first, using the IDs actually returned by the API. Codes are uppercase. Example data is fictional for demonstration purposes. Create a second airport before creating a flight.

```json
{
  "flightNumber": "AC101",
  "airlineId": 1,
  "aircraftId": 1,
  "originAirportId": 1,
  "destinationAirportId": 2,
  "departureGateId": null,
  "arrivalGateId": null,
  "scheduledDeparture": "2026-12-05T12:00:00Z",
  "scheduledArrival": "2026-12-05T15:00:00Z",
  "status": "SCHEDULED"
}
```

Responses contain the corresponding request fields plus `id`. Aircraft also returns `airlineName`; Gate returns `airportCode`; Flight also returns `airlineName`, `aircraftModel`, `originAirportCode`, `destinationAirportCode`, `departureGateNumber`, `arrivalGateNumber`. Gate IDs and their descriptive gate numbers may be null. Timestamps use ISO 8601 UTC; UI can convert using the airport timezone.

Flight statuses: `SCHEDULED`, `BOARDING`, `DELAYED`, `DEPARTED`, `ARRIVED`, `CANCELLED`.

Additional GET endpoints (relative to `/api`):
- `/flights/arrivals?airportId=1` (ordered by arrival)
- `/flights/departures?airportId=1` (ordered by departure)
- `/flights?status=DELAYED&flightNumber=AC` (either filter optional; combined filters supported)
- `/gates?airportId=1`

HTTP statuses: GET/PUT 200, POST 201 with Location header, DELETE 204, invalid input 400, missing resource 404, data integrity conflict 409.

Validation error example: `{"status":400,"message":"Validation failed","errors":{"name":"must not be blank"}}`. Other handled errors have an empty `errors` object. Deletion of referenced records is rejected rather than cascading. A gate or aircraft referenced by a flight cannot be reassigned to another airport or airline respectively. The API also checks arrival/departure order, different airports, aircraft airline and gate ownership.

CORS: defaults to React/Vite localhost port 5173. Set `APP_CORS_ORIGINS` to a comma-separated list of permitted frontend origins. CORS is not authentication; the generated endpoints are for local development. Before exposing write endpoints on AWS, agree and implement admin access control or restrict demo access.

Team review required: confirm DTO names, filters, expected error handling and admin access strategy before treating this contract as final.
