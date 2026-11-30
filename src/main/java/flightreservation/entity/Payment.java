package flightreservation.entity;

import java.time.LocalDate;

/**
 * <<entity>> Payment — a (simulated) payment. The payment method is a PaymentStrategy,
 * so credit and debit cards (and future methods) are interchangeable.
 * Status: PENDING -> COMPLETED | FAILED, and COMPLETED -> REFUNDED when the reservation is cancelled.
 */
public class Payment {
    public static final String PENDING = "PENDING";
    public static final String COMPLETED = "COMPLETED";
    public static final String FAILED = "FAILED";
    public static final String REFUNDED = "REFUNDED";

    private int paymentID;
    private double amount;
    private LocalDate date;
    private String status;
    private PaymentStrategy method;

    public Payment(double amount, PaymentStrategy method) {
        this.amount = amount;
        this.method = method;
        this.date = LocalDate.now();
        this.status = PENDING;
    }

    /** Used when a payment is loaded from the database. */
    public Payment(int paymentID, double amount, LocalDate date, String status, PaymentStrategy method) {
        this.paymentID = paymentID;
        this.amount = amount;
        this.date = date;
        this.status = status;
        this.method = method;
    }

    public boolean process() {
        boolean success = method != null && method.pay(amount);
        this.status = success ? COMPLETED : FAILED;
        return success;
    }

    public final PaymentStrategy getMethod() {
        return this.method;
    }

    public void setMethod(PaymentStrategy method) {
        this.method = method;
    }

    public final double getAmount() {
        return this.amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public final String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public final int getPaymentID() {
        return this.paymentID;
    }

    public void setPaymentID(int paymentID) {
        this.paymentID = paymentID;
    }

    public final LocalDate getDate() {
        return this.date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }
}
