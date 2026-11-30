package flightreservation.control;

import flightreservation.data.DatabaseManager;
import flightreservation.entity.Customer;
import flightreservation.entity.Flight;
import flightreservation.entity.Payment;
import flightreservation.entity.Reservation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * <<control>> ReservationController — make, modify, cancel and list reservations.
 * Methods throw IllegalArgumentException / IllegalStateException with a user-readable message
 * when a request cannot be honoured; boundary classes show that message.
 */
public class ReservationController {
    private static final String SEAT_LETTERS = "ABCD";

    private final DatabaseManager db;

    public ReservationController() {
        this.db = DatabaseManager.getInstance();
    }

    /** Books the first free seats of the flight. */
    public Reservation createReservation(Customer c, Flight f, int seats) {
        return createReservation(c, f, seats, null);
    }

    /** Books the given seat numbers (seats.size() must equal seats); null picks the first free ones. */
    public Reservation createReservation(Customer c, Flight f, int seats, List<String> seatNumbers) {
        if (c == null || f == null) {
            throw new IllegalArgumentException("A customer and a flight are required.");
        }
        if (seats <= 0) {
            throw new IllegalArgumentException("Select at least one seat.");
        }
        Flight flight = db.getFlight(f.getFlightNumber()); // always book against the stored state
        if (flight == null) {
            throw new IllegalStateException("Flight " + f.getFlightNumber() + " no longer exists.");
        }
        if (flight.getAvailableSeats() < seats) {
            throw new IllegalStateException("Only " + flight.getAvailableSeats() + " seat(s) are left on this flight.");
        }
        Set<String> taken = db.getTakenSeats(flight.getFlightNumber());
        List<String> chosen;
        if (seatNumbers == null || seatNumbers.isEmpty()) {
            chosen = firstFreeSeats(flight, taken, seats);
        } else {
            chosen = new ArrayList<>(seatNumbers);
            validateSeatChoice(flight, taken, chosen, seats);
        }
        for (int i = 0; i < seats; i++) {
            if (!flight.reserveSeat()) {
                throw new IllegalStateException("This flight is not open for booking (status: "
                        + flight.getStatus() + ").");
            }
        }
        Reservation reservation = new Reservation(c, flight, seats);
        reservation.setSeatNumbers(chosen);
        db.saveReservation(reservation);
        c.addReservation(reservation);
        return reservation;
    }

    /** @return false when the reservation does not exist or is already cancelled */
    public boolean cancelReservation(int reservationID) {
        Reservation reservation = db.getReservation(reservationID);
        if (reservation == null || reservation.isCancelled()) {
            return false;
        }
        reservation.cancel();
        Flight flight = reservation.getFlight();
        for (int i = 0; i < reservation.getNumSeats(); i++) {
            flight.releaseSeat();
        }
        Payment payment = reservation.getPayment();
        if (payment != null && Payment.COMPLETED.equals(payment.getStatus())) {
            payment.setStatus(Payment.REFUNDED); // simulated refund
        }
        db.updateReservation(reservation);
        return true;
    }

    /**
     * Changes the number of seats of a reservation (extra seats are the first free ones, removed
     * seats are taken from the end of the list).
     */
    public boolean modifyReservation(int reservationID, int newSeats) {
        Reservation reservation = db.getReservation(reservationID);
        if (reservation == null) {
            return false;
        }
        if (reservation.isCancelled()) {
            throw new IllegalStateException("A cancelled reservation cannot be modified.");
        }
        if (newSeats <= 0) {
            throw new IllegalArgumentException("A reservation needs at least one seat. Cancel it instead.");
        }
        Flight flight = reservation.getFlight();
        int difference = newSeats - reservation.getNumSeats();
        List<String> seats = new ArrayList<>(reservation.getSeatNumbers());

        if (difference > 0) {
            if (flight.getAvailableSeats() < difference) {
                throw new IllegalStateException("Only " + flight.getAvailableSeats() + " more seat(s) are available.");
            }
            seats.addAll(firstFreeSeats(flight, db.getTakenSeats(flight.getFlightNumber()), difference));
            for (int i = 0; i < difference; i++) {
                if (!flight.reserveSeat()) {
                    throw new IllegalStateException("This flight is not open for booking (status: "
                            + flight.getStatus() + ").");
                }
            }
        } else if (difference < 0) {
            for (int i = 0; i < -difference; i++) {
                seats.remove(seats.size() - 1);
                flight.releaseSeat();
            }
        } else {
            return true;
        }
        reservation.setNumSeats(newSeats);
        reservation.setSeatNumbers(seats);
        Payment payment = reservation.getPayment();
        if (payment != null && Payment.COMPLETED.equals(payment.getStatus())) {
            payment.setAmount(reservation.getTotalPrice()); // simulated price adjustment
        }
        db.updateReservation(reservation);
        return true;
    }

    public List<Reservation> getCustomerReservations(int customerID) {
        return db.getReservationsByCustomer(customerID);
    }

    public String generateConfirmation(Reservation r) {
        return """
        =====
        RESERVATION CONFIRMATION
        =====

        Reservation ID: %d
        Flight: %s (%s -> %s)
        Date: %s  Depart: %s  Arrive: %s
        Seats (%d): %s
        Total price: $%.2f
        Status: %s
        """.formatted(r.getReservationID(), r.getFlight().getFlightNumber(), r.getFlight().getOrigin(),
                r.getFlight().getDestination(), r.getFlight().getDepartureDate(),
                r.getFlight().getDepartureTime(), r.getFlight().getArrivalTime(), r.getNumSeats(),
                String.join(", ", r.getSeatNumbers()), r.getTotalPrice(), r.getStatus());
    }

    /** Seat numbers still free on a flight, in seat-map order (for the seat-selection screen). */
    public List<String> getAvailableSeatNumbers(Flight flight) {
        Set<String> taken = db.getTakenSeats(flight.getFlightNumber());
        List<String> free = new ArrayList<>();
        for (String seat : seatLayout(flight)) {
            if (!taken.contains(seat)) {
                free.add(seat);
            }
        }
        return free;
    }

    // ------------------------------------------------------------------ seat helpers

    /** Seat labels of the plane: 1A 1B 1C 1D 2A ... one per unit of capacity. */
    private static List<String> seatLayout(Flight flight) {
        List<String> layout = new ArrayList<>();
        for (int i = 0; i < flight.getCapacity(); i++) {
            layout.add((i / SEAT_LETTERS.length() + 1) + "" + SEAT_LETTERS.charAt(i % SEAT_LETTERS.length()));
        }
        return layout;
    }

    private List<String> firstFreeSeats(Flight flight, Set<String> taken, int count) {
        List<String> chosen = new ArrayList<>();
        for (String seat : seatLayout(flight)) {
            if (chosen.size() == count) {
                break;
            }
            if (!taken.contains(seat)) {
                chosen.add(seat);
            }
        }
        if (chosen.size() < count) {
            throw new IllegalStateException("Not enough free seats on this flight.");
        }
        return chosen;
    }

    private void validateSeatChoice(Flight flight, Set<String> taken, List<String> chosen, int seats) {
        if (chosen.size() != seats || new HashSet<>(chosen).size() != seats) {
            throw new IllegalArgumentException("Select exactly " + seats + " different seat(s).");
        }
        List<String> layout = seatLayout(flight);
        for (String seat : chosen) {
            if (!layout.contains(seat)) {
                throw new IllegalArgumentException("Seat " + seat + " does not exist on this flight.");
            }
            if (taken.contains(seat)) {
                throw new IllegalStateException("Seat " + seat + " has just been taken. Please choose again.");
            }
        }
    }
}
