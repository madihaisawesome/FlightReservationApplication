package flightreservation.control;

import flightreservation.data.DatabaseManager;
import flightreservation.entity.CreditCardPayment;
import flightreservation.entity.Customer;
import flightreservation.entity.DebitCardPayment;
import flightreservation.entity.Payment;
import flightreservation.entity.PaymentStrategy;
import flightreservation.entity.Reservation;

import java.time.YearMonth;

/** <<control>> PaymentController — simulated payment processing and receipts. */
public class PaymentController {

    private final DatabaseManager db;

    public PaymentController() {
        this.db = DatabaseManager.getInstance();
    }

    public Reservation getReservation(int reservationID) {
        return db.getReservation(reservationID);
    }

    /**
     * Pays the full price of a reservation with the chosen method. On success the payment is
     * stored and the reservation becomes CONFIRMED.
     * @return the completed Payment, or null when the card is invalid, the reservation is
     *         cancelled or already paid, or the payment fails
     */
    public Payment processPayment(Reservation r, PaymentStrategy card) {
        if (r == null || r.isCancelled() || !validateCard(card)) {
            return null;
        }
        Payment existing = r.getPayment();
        if (existing != null && Payment.COMPLETED.equals(existing.getStatus())) {
            return null; // already paid
        }
        Payment payment = new Payment(r.getTotalPrice(), card);
        if (payment.process()) {
            r.setPayment(payment);
            r.confirm();
            db.updateReservation(r); // stores the payment and the new reservation status
            return payment;
        }
        db.savePayment(payment, r.getReservationID()); // keep a record of the failed attempt
        return null;
    }

    public String generateReceipt(Payment p) {
        return """
        =====
        FLIGHT RESERVATION APPLICATION
        Payment ID %d
        =====

        DATE: %s
        PAYMENT METHOD: %s
        STATUS: %s

        TOTAL: $%.2f
        """.formatted(p.getPaymentID(), p.getDate(), p.getMethod().getClass().getSimpleName(),
                p.getStatus(), p.getAmount());
    }

    /** Receipt that also names the customer. */
    public String generateReceipt(Payment p, Customer c) {
        return generateReceipt(p) + "CUSTOMER: " + c.getName() + "\n";
    }

    /** Simulated card check: well-formed number, expiry and security code (no real processor). */
    private boolean validateCard(PaymentStrategy card) {
        if (card instanceof CreditCardPayment cc) {
            return isDigits(cc.getCardNumber(), 16, 16) && isDigits(cc.getCvv(), 3, 4)
                    && notExpired(cc.getExpiryDate()) && cc.getCardHolder() != null
                    && !cc.getCardHolder().isBlank();
        }
        if (card instanceof DebitCardPayment dc) {
            return isDigits(dc.getCardNumber(), 16, 16);
        }
        return false;
    }

    private static boolean isDigits(String s, int min, int max) {
        if (s == null) {
            return false;
        }
        String digits = s.replace(" ", "");
        return digits.matches("\\d{" + min + "," + max + "}");
    }

    /** Expiry in MM/YY; a card is valid through the end of its expiry month. */
    private static boolean notExpired(String expiry) {
        if (expiry == null || !expiry.trim().matches("\\d{2}/\\d{2}")) {
            return false;
        }
        try {
            String[] parts = expiry.trim().split("/");
            YearMonth ym = YearMonth.of(2000 + Integer.parseInt(parts[1]), Integer.parseInt(parts[0]));
            return !ym.isBefore(YearMonth.now());
        } catch (java.time.DateTimeException e) {
            return false;
        }
    }
}
