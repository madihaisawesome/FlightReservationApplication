package flightreservation.control;

import flightreservation.data.DatabaseManager;
import flightreservation.entity.Flight;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** <<control>> FlightController — flight search and (admin) flight management. */
public class FlightController {
    private final DatabaseManager db;

    public FlightController() {
        this.db = DatabaseManager.getInstance();
    }

    /**
     * Blank criteria are ignored. date is YYYY-MM-DD.
     * @throws IllegalArgumentException when the date cannot be parsed
     */
    public List<Flight> searchFlights(String origin, String destination, String date, String airline) {
        LocalDate day = null;
        if (date != null && !date.isBlank()) {
            try {
                day = LocalDate.parse(date.trim());
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("Date must be in the format YYYY-MM-DD.");
            }
        }
        return db.getFlights(origin, destination, day, airline);
    }

    public Flight getFlightDetails(String flightNumber) {
        return db.getFlight(flightNumber);
    }

    /** @throws IllegalArgumentException when the flight number exists or the data is invalid */
    public void addFlight(Flight flight) {
        validate(flight);
        if (db.getFlight(flight.getFlightNumber()) != null) {
            throw new IllegalArgumentException("Flight number " + flight.getFlightNumber() + " already exists.");
        }
        if (flight.getStatus() == null || flight.getStatus().isBlank()) {
            flight.setStatus("Scheduled");
        }
        db.saveFlight(flight);
    }

    public boolean updateFlight(Flight flight) {
        validate(flight);
        return db.updateFlight(flight);
    }

    public List<Flight> viewAllFlightsByAirline(String airline) {
        return db.getFlights(null, null, null, airline);
    }

    public List<Flight> getAllFlights() {
        return db.getAllFlights();
    }

    /** Marks a flight Cancelled so it can no longer be booked. */
    public boolean cancelFlight(String flightNumber) {
        Flight flight = db.getFlight(flightNumber);
        if (flight == null) {
            return false;
        }
        flight.setStatus("Cancelled");
        return db.updateFlight(flight);
    }

    /**
     * Removes a flight.
     * @throws IllegalStateException when the flight still has active reservations
     */
    public boolean removeFlight(String flightNumber) {
        int active = db.countActiveReservations(flightNumber);
        if (active > 0) {
            throw new IllegalStateException("Flight " + flightNumber + " still has " + active
                    + " active reservation(s). Cancel them first.");
        }
        return db.deleteFlight(flightNumber);
    }

    private static void validate(Flight f) {
        if (f == null || f.getFlightNumber() == null || f.getFlightNumber().isBlank()
                || f.getAirline() == null || f.getAirline().isBlank()
                || f.getOrigin() == null || f.getOrigin().isBlank()
                || f.getDestination() == null || f.getDestination().isBlank()
                || f.getDepartureDate() == null || f.getDepartureTime() == null || f.getArrivalTime() == null) {
            throw new IllegalArgumentException("All flight fields are required.");
        }
        if (f.getCapacity() <= 0) {
            throw new IllegalArgumentException("Capacity must be greater than zero.");
        }
        if (f.getPrice() < 0) {
            throw new IllegalArgumentException("Price cannot be negative.");
        }
        if (f.getBookedSeats() > f.getCapacity()) {
            throw new IllegalArgumentException("Capacity cannot be lower than the " + f.getBookedSeats()
                    + " seats already booked.");
        }
    }
}
