package flightreservation.entity;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * <<entity>> Reservation — a customer's booking of one or more seats on a flight.
 * Status: PENDING (awaiting payment) -> CONFIRMED (paid) -> CANCELLED.
 * A reservation has 0..1 Payment.
 */
public class Reservation {
    public static final String PENDING = "PENDING";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";

    private int reservationID;
    private Customer customer;
    private Flight flight;
    private int numSeats;
    private List<String> seatNumbers = new ArrayList<>();
    private LocalDate bookingDate;
    private String status;
    private Payment payment;

    public Reservation(Customer customer, Flight flight, int numSeats) {
        this.customer = customer;
        this.flight = flight;
        this.numSeats = numSeats;
        this.bookingDate = LocalDate.now();
        this.status = PENDING;
    }

    /** Used when a reservation is loaded from the database. */
    public Reservation(int reservationID, Customer customer, Flight flight, int numSeats,
                       List<String> seatNumbers, LocalDate bookingDate, String status) {
        this.reservationID = reservationID;
        this.customer = customer;
        this.flight = flight;
        this.numSeats = numSeats;
        this.seatNumbers = new ArrayList<>(seatNumbers);
        this.bookingDate = bookingDate;
        this.status = status;
    }

    public double getTotalPrice() {
        return numSeats * flight.getPrice();
    }

    public void confirm() {
        this.status = CONFIRMED;
    }

    public void cancel() {
        this.status = CANCELLED;
    }

    public boolean isCancelled() {
        return CANCELLED.equals(status);
    }

    public final String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public final Payment getPayment() {
        return this.payment;
    }

    public void setPayment(Payment payment) {
        this.payment = payment;
    }

    public final int getNumSeats() {
        return this.numSeats;
    }

    public void setNumSeats(int numSeats) {
        this.numSeats = numSeats;
    }

    public final Customer getCustomer() {
        return this.customer;
    }

    public void setCustomer(Customer customer) {
        this.customer = customer;
    }

    public final Flight getFlight() {
        return this.flight;
    }

    public void setFlight(Flight flight) {
        this.flight = flight;
    }

    public final List<String> getSeatNumbers() {
        return this.seatNumbers;
    }

    public void setSeatNumbers(List<String> seatNumbers) {
        this.seatNumbers = new ArrayList<>(seatNumbers);
    }

    public final LocalDate getBookingDate() {
        return this.bookingDate;
    }

    public void setBookingDate(LocalDate bookingDate) {
        this.bookingDate = bookingDate;
    }

    public final int getReservationID() {
        return this.reservationID;
    }

    public void setReservationID(int reservationID) {
        this.reservationID = reservationID;
    }

    @Override
    public String toString() {
        return "#" + reservationID + " " + flight.getFlightNumber() + " " + seatNumbers + " [" + status + "]";
    }
}
